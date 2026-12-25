#!/usr/bin/env bash
set -euo pipefail

# ==========================================
# mall 一键部署：中间件 + 全部应用
# ==========================================
# 用法：
#   ./deploy.sh                 # dev 环境
#   ./deploy.sh -e prod         # prod 环境
#   ./deploy.sh --with-admin    # 同时启动 Dubbo Admin
#
# 应用按依赖模块的源码/POM/部署配置哈希增量部署：
# 哈希未变化、镜像存在且容器正在运行时跳过；否则重建镜像并强制重建容器。

ENV="dev"
WITH_ADMIN="false"

usage() {
    cat <<'EOF'
用法: ./deploy.sh [-e|--env dev|prod] [--with-admin]

  -e, --env     部署环境，默认 dev；对应 .env.<ENV> 与 Spring profile
  --with-admin  同时启动 Dubbo Admin 控制台（默认不启动）
  -h, --help    显示帮助
EOF
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        -e|--env)
            [[ $# -ge 2 ]] || { echo "ERROR: $1 缺少参数"; exit 1; }
            ENV="$2"; shift 2 ;;
        --with-admin)
            WITH_ADMIN="true"; shift ;;
        -h|--help)
            usage; exit 0 ;;
        *)
            echo "ERROR: 未知参数 $1"; usage; exit 1 ;;
    esac
done

if [[ "$ENV" != "dev" && "$ENV" != "prod" ]]; then
    echo "ERROR: 仅支持 dev / prod，当前: $ENV"
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/../.." && pwd)"
cd "$SCRIPT_DIR"

ENV_FILE=".env.${ENV}"
SECRETS_DIR="secrets/${ENV}"
STATE_DIR=".deploy-state/${ENV}"
APP_COMPOSE="docker-compose.app.yml"
MIDDLEWARE_COMPOSE="docker-compose.middleware.yml"
BROKER_CONF="./rocketmq/${ENV}/broker.conf"

log()  { echo ">>> $*"; }
warn() { echo "WARN: $*"; }
die()  { echo "ERROR: $*" >&2; exit 1; }

command -v docker >/dev/null 2>&1 || die "docker 未安装"
docker compose version >/dev/null 2>&1 || die "docker compose v2 未安装"
command -v openssl >/dev/null 2>&1 || die "openssl 未安装"

gen_password() {
    openssl rand -base64 32 2>/dev/null | tr -d '/+=' | head -c 24
}

# ------------------------------------------
# 1. 环境变量文件：不存在则生成，存在则补齐新增必填项
# ------------------------------------------
ensure_env_value() {
    local key="$1" value="$2"
    if ! grep -q "^${key}=" "$ENV_FILE"; then
        # 旧文件可能没有末尾换行，先补一个，避免与最后一行粘连
        if [[ -s "$ENV_FILE" && -n "$(tail -c 1 "$ENV_FILE")" ]]; then
            printf '\n' >> "$ENV_FILE"
        fi
        printf '%s=%s\n' "$key" "$value" >> "$ENV_FILE"
        log "已为 ${ENV_FILE} 补充 ${key}"
    fi
}

if [[ ! -f "$ENV_FILE" ]]; then
    log "生成 ${ENV_FILE}"
    cat > "$ENV_FILE" <<EOF
# mall ${ENV} 环境配置，由 deploy.sh 首次生成
# 重置方式：删除本文件和 ${SECRETS_DIR}/ 后重新执行 ./deploy.sh -e ${ENV}

# ==================== MySQL ====================
MYSQL_ROOT_PASSWORD=$(gen_password)
MYSQL_PASSWORD=$(gen_password)

# ==================== Redis ====================
REDIS_PASSWORD=$(gen_password)

# ==================== Nacos ====================
NACOS_MYSQL_ROOT_PASSWORD=$(gen_password)
NACOS_MYSQL_PASSWORD=$(gen_password)
NACOS_AUTH_TOKEN=$(openssl rand -base64 64 | tr -d '/+=' | head -c 64)
NACOS_AUTH_IDENTITY_KEY=serverIdentity
NACOS_AUTH_IDENTITY_VALUE=security
NACOS_USERNAME=nacos
NACOS_PASSWORD=nacos

# ==================== Dubbo Admin ====================
DUBBO_ADMIN_USER=root
DUBBO_ADMIN_PASSWORD=root

# ==================== Elasticsearch ====================
ES_PASSWORD=$(gen_password)
KIBANA_SYSTEM_PASSWORD=$(gen_password)

# ==================== RocketMQ ====================
ROCKETMQ_BROKER_CONF=${BROKER_CONF}

# ==================== 应用 ====================
SPRING_PROFILES_ACTIVE=${ENV}
JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')
WORKER_ID=0
TRACING_SAMPLE=$([[ "$ENV" == "dev" ]] && echo "1.0" || echo "0.1")
APP_VERSION=1.0.0
EOF
    chmod 600 "$ENV_FILE"
fi

# 兼容早期已存在但缺少新变量的 env 文件
ensure_env_value "SPRING_PROFILES_ACTIVE" "$ENV"
ensure_env_value "JWT_SECRET" "$(openssl rand -base64 48 | tr -d '\n')"
ensure_env_value "APP_VERSION" "1.0.0"
ensure_env_value "ROCKETMQ_BROKER_CONF" "$BROKER_CONF"

mkdir -p "$SECRETS_DIR" "$STATE_DIR"
chmod 700 "$SECRETS_DIR"

# 脚本自身只需要 APP_VERSION 来决定镜像 tag；不要 source 整个 env 文件，
# 避免用户自定义密码中的空格、#、$ 等字符被 shell 重新解释。
APP_VERSION=$(grep '^APP_VERSION=' "$ENV_FILE" | tail -1 | cut -d= -f2- || true)
APP_VERSION="${APP_VERSION:-1.0.0}"

# 保留 secrets 文件生成约定，供其他部署方式使用
declare -A SECRET_MAP=(
    ["mysql_root_password"]="MYSQL_ROOT_PASSWORD"
    ["mysql_password"]="MYSQL_PASSWORD"
    ["redis_password"]="REDIS_PASSWORD"
    ["nacos_mysql_root_password"]="NACOS_MYSQL_ROOT_PASSWORD"
    ["nacos_mysql_password"]="NACOS_MYSQL_PASSWORD"
    ["es_password"]="ES_PASSWORD"
)
for file in "${!SECRET_MAP[@]}"; do
    var="${SECRET_MAP[$file]}"
    if [[ ! -f "${SECRETS_DIR}/${file}" ]] && grep -q "^${var}=" "$ENV_FILE"; then
        grep "^${var}=" "$ENV_FILE" | cut -d= -f2- > "${SECRETS_DIR}/${file}"
    fi
done
chmod 600 "$SECRETS_DIR"/* 2>/dev/null || true

# ------------------------------------------
# 2. 首次初始化资产：Nacos SQL、RocketMQ 配置、Docker 网络
# ------------------------------------------
mkdir -p nacos-init-sql
if [[ ! -f nacos-init-sql/01-nacos-schema.sql ]]; then
    log "从 Nacos 镜像提取建表脚本"
    cid=$(docker create nacos/nacos-server:v2.4.3)
    docker cp "$cid":/home/nacos/conf/mysql-schema.sql nacos-init-sql/01-nacos-schema.sql
    docker rm "$cid" >/dev/null
fi
if [[ ! -f nacos-init-sql/02-init-admin-user.sql ]]; then
    cat > nacos-init-sql/02-init-admin-user.sql <<'EOF'
USE `nacos_config`;
INSERT INTO `users` (`username`, `password`, `enabled`)
VALUES ('nacos', '$2a$10$EuWPZHzz32dJN7jexM34MOeYirDdFAZm2kuWj7VEOJhhZkDrxfvUu', TRUE);
INSERT INTO `roles` (`username`, `role`)
VALUES ('nacos', 'ROLE_ADMIN');
EOF
fi

mkdir -p "rocketmq/${ENV}"
if [[ ! -f "$BROKER_CONF" ]]; then
    # Compose 内部的 Broker/Dashboard/应用通过容器名访问；
    # 宿主机 IDE 调试请将 ROCKETMQ_BROKER_CONF 指向 rocketmq/ide/broker.conf
    BROKER_IP="mall-rocketmq-broker"
    cat > "$BROKER_CONF" <<EOF
brokerClusterName = DefaultCluster
brokerName = broker-a
brokerId = 0
deleteWhen = 04
fileReservedTime = 48
brokerRole = ASYNC_MASTER
flushDiskType = ASYNC_FLUSH
autoCreateTopicEnable = true
autoCreateSubscriptionGroup = true
listenPort = 10911
namesrvAddr = mall-rocketmq-namesrv:9876
brokerIP1 = ${BROKER_IP}
EOF
fi

if ! docker network inspect mall-net >/dev/null 2>&1; then
    log "创建 Docker 网络 mall-net"
    docker network create mall-net
fi

chmod 644 init-sql/*.sql nacos-init-sql/*.sql 2>/dev/null || true
chmod 644 "$BROKER_CONF"

# ------------------------------------------
# 3. 启动中间件（Compose 仅重建配置变化的容器）
# ------------------------------------------
COMPOSE=(docker compose --env-file "$ENV_FILE" -f "$MIDDLEWARE_COMPOSE")
if [[ "$WITH_ADMIN" == "true" ]]; then
    COMPOSE+=(--profile admin)
fi

log "启动/收敛中间件（${ENV}）"
"${COMPOSE[@]}" up -d

# 等待关键有健康检查的中间件就绪，避免应用刚启动就因依赖不可用而失败
wait_healthy() {
    local container="$1" timeout="${2:-180}" elapsed=0 status
    while (( elapsed < timeout )); do
        status=$(docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' \
            "$container" 2>/dev/null || echo "missing")
        [[ "$status" == "healthy" || "$status" == "running" ]] && return 0
        sleep 5
        elapsed=$((elapsed + 5))
    done
    warn "${container} 在 ${timeout}s 内未就绪（当前: ${status:-unknown}），继续部署应用"
}

wait_healthy mall-mysql-db 180
wait_healthy mall-nacos 180
wait_healthy mall-redis 120

# ------------------------------------------
# 4. 应用增量构建与部署
# ------------------------------------------
# 服务名|镜像名|模块路径|端口|参与哈希的源码目录
APPS=(
    "mall-product-provider|mall/mall-product-provider|mall-product/mall-product-provider|8082|mall-comm mall-product"
    "mall-user-provider|mall/mall-user-provider|mall-user/mall-user-provider|8085|mall-comm mall-user"
    "mall-inventory-provider|mall/mall-inventory-provider|mall-inventory/mall-inventory-provider|8086|mall-comm mall-inventory"
    "mall-order-provider|mall/mall-order-provider|mall-order/mall-order-provider|8087|mall-comm mall-order mall-product/mall-product-api mall-inventory/mall-inventory-api mall-user/mall-user-api"
    "mall-auth|mall/mall-auth|mall-auth|8084|mall-comm mall-auth mall-user/mall-user-api"
    "mall-bff-admin|mall/mall-bff-admin|mall-bff/mall-bff-admin|9801|mall-comm mall-product/mall-product-api mall-inventory/mall-inventory-api mall-bff"
)

calc_hash() {
    local source_dirs="$1"
    local files=()
    local dir

    # 根 POM 与所有模块 POM：依赖管理变化会影响全部应用
    while IFS= read -r f; do files+=("$f"); done < <(find . -name pom.xml -not -path "*/target/*" -type f | sort)
    files+=("Dockerfile" "docker/maven-settings.xml" \
            "deploy/docker-compose/${APP_COMPOSE}" "deploy/docker-compose/${ENV_FILE}")

    for dir in $source_dirs; do
        while IFS= read -r f; do files+=("$f"); done < <(
            find "$dir" -type f -not -path "*/target/*" -not -path "*/src/test/*" | sort)
    done

    # 宿主端口覆盖属于部署配置，变化时也必须重建容器；仅影响 Compose，
    # 但纳入同一个哈希可保证“配置变化即重新部署”的判断简单一致。
    {
        sha256sum "${files[@]}"
        printf 'PORT_OVERRIDES product=%s user=%s inventory=%s order=%s auth=%s bff=%s\n' \
            "${PRODUCT_HTTP_PORT:-}:${PRODUCT_DUBBO_PORT:-}" \
            "${USER_HTTP_PORT:-}:${USER_DUBBO_PORT:-}" \
            "${INVENTORY_HTTP_PORT:-}:${INVENTORY_DUBBO_PORT:-}:${INVENTORY_QOS_PORT:-}" \
            "${ORDER_HTTP_PORT:-}:${ORDER_DUBBO_PORT:-}" \
            "${AUTH_HTTP_PORT:-}" \
            "${BFF_HTTP_PORT:-}"
    } | sha256sum | awk '{print $1}'
}

cd "$REPO_ROOT"

for entry in "${APPS[@]}"; do
    IFS='|' read -r service image module port source_dirs <<< "$entry"
    hash=$(calc_hash "$source_dirs")
    hash_file="$SCRIPT_DIR/$STATE_DIR/${service}.sha256"
    image_ref="${image}:${APP_VERSION}"

    previous=""
    [[ -f "$hash_file" ]] && previous=$(cat "$hash_file")

    running=$(docker inspect -f '{{.State.Running}}' "$service" 2>/dev/null || echo "false")
    image_exists="false"
    docker image inspect "$image_ref" >/dev/null 2>&1 && image_exists="true"

    if [[ "$hash" == "$previous" && "$image_exists" == "true" && "$running" == "true" ]]; then
        log "跳过 ${service}：源码与部署配置未变化，容器运行中"
        continue
    fi

    reason="源码/配置有变化"
    [[ "$image_exists" != "true" ]] && reason="镜像不存在"
    [[ "$running" != "true" ]] && reason="容器未运行"
    log "部署 ${service}（${reason}）"

    docker build \
        --build-arg "MODULE_PATH=${module}" \
        --build-arg "APP_PORT=${port}" \
        -t "$image_ref" \
        -f Dockerfile .

    (
        cd "$SCRIPT_DIR"
        docker compose --env-file "$ENV_FILE" -f "$APP_COMPOSE" \
            up -d --no-deps --force-recreate "$service"
    )

    printf '%s\n' "$hash" > "$hash_file"
done

echo ""
log "部署完成（${ENV}）"
echo "  健康检查: cd deploy/docker-compose && ./healthcheck.sh -e ${ENV}"
echo "  查看应用: docker compose --env-file deploy/docker-compose/${ENV_FILE} \\"
echo "              -f deploy/docker-compose/${APP_COMPOSE} ps"
if [[ "$WITH_ADMIN" != "true" ]]; then
    echo "  Dubbo Admin 未启动；需要时加 --with-admin"
fi
