# syntax=docker/dockerfile:1

# ==================== 构建阶段 ====================
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /build

# 由 deploy.sh 传入：mall-product/mall-product-provider、
# mall-bff/mall-bff-admin、mall-auth 或
# mall-user/mall-user-provider
ARG MODULE_PATH

# 国内构建走阿里云 Maven 镜像，避免直连 Central 过慢
COPY docker/maven-settings.xml /usr/share/maven/conf/settings.xml

# 复制全部 POM 与源码。根 pom 聚合了所有模块，reactor 解析要求 POM 完整；
# 只构建 -pl 指定模块及其 -am 上游依赖，未选中的模块不会打包。
COPY . .

RUN --mount=type=cache,target=/root/.m2/repository \
    mvn -B -pl "$MODULE_PATH" -am clean package -DskipTests

# ==================== 运行阶段 ====================
FROM eclipse-temurin:21-jre-jammy

ARG MODULE_PATH
ARG APP_PORT=8080
ENV APP_PORT=${APP_PORT}

# curl 用于健康检查，tzdata 设置时区
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl tzdata \
    && ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone \
    && rm -rf /var/lib/apt/lists/*

# -m 创建家目录：Dubbo ~/.dubbo 与 Nacos 客户端 ~/logs/nacos 需要可写
RUN groupadd -r mall \
    && useradd -r -m -d /home/mall -g mall -s /sbin/nologin mall

WORKDIR /app

# 构建阶段产物为所选模块的 Spring Boot fat jar
COPY --from=builder /build/${MODULE_PATH}/target/*.jar /app/app.jar

RUN mkdir -p /app/dumps && chown -R mall:mall /app /home/mall

USER mall

ENV JAVA_OPTS="-XX:+UseContainerSupport \
    -XX:MaxRAMPercentage=75.0 \
    -XX:+UseG1GC \
    -XX:MaxGCPauseMillis=200 \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=/app/dumps \
    -Djava.security.egd=file:/dev/./urandom \
    -Duser.timezone=Asia/Shanghai"

EXPOSE ${APP_PORT}

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f "http://localhost:${APP_PORT}/actuator/health" || exit 1

# exec 形式确保 Java 为 PID 1，可接收 SIGTERM 优雅停机
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
