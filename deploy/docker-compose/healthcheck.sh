#!/usr/bin/env bash
set -uo pipefail

# ==========================================
# mall 全量健康检查：中间件 + 所有应用
# ==========================================
# 用法：
#   ./healthcheck.sh              # dev
#   ./healthcheck.sh -e prod      # prod
#   ./healthcheck.sh dev          # 兼容旧写法

ENV="dev"
while [[ $# -gt 0 ]]; do
    case "$1" in
        -e|--env) ENV="${2:?缺少环境名}"; shift 2 ;;
        -h|--help)
            echo "用法: ./healthcheck.sh [-e|--env dev|prod]"; exit 0 ;;
        *) ENV="$1"; shift ;;
    esac
done

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"
ENV_FILE=".env.${ENV}"

if [[ ! -f "$ENV_FILE" ]]; then
    echo "ERROR: ${ENV_FILE} 不存在，请先执行 ./deploy.sh -e ${ENV}"
    exit 1
fi

env_value() {
    local key="$1"
    grep "^${key}=" "$ENV_FILE" 2>/dev/null | tail -1 | cut -d= -f2-
}

# 宿主端口与 docker-compose.app.yml 的覆盖变量保持一致；shell 环境变量优先
PRODUCT_HTTP_PORT="${PRODUCT_HTTP_PORT:-$(env_value PRODUCT_HTTP_PORT)}"
USER_HTTP_PORT="${USER_HTTP_PORT:-$(env_value USER_HTTP_PORT)}"
INVENTORY_HTTP_PORT="${INVENTORY_HTTP_PORT:-$(env_value INVENTORY_HTTP_PORT)}"
ORDER_HTTP_PORT="${ORDER_HTTP_PORT:-$(env_value ORDER_HTTP_PORT)}"
AUTH_HTTP_PORT="${AUTH_HTTP_PORT:-$(env_value AUTH_HTTP_PORT)}"
BFF_HTTP_PORT="${BFF_HTTP_PORT:-$(env_value BFF_HTTP_PORT)}"
PRODUCT_HTTP_PORT="${PRODUCT_HTTP_PORT:-8082}"
USER_HTTP_PORT="${USER_HTTP_PORT:-8085}"
INVENTORY_HTTP_PORT="${INVENTORY_HTTP_PORT:-8086}"
ORDER_HTTP_PORT="${ORDER_HTTP_PORT:-8087}"
AUTH_HTTP_PORT="${AUTH_HTTP_PORT:-8084}"
BFF_HTTP_PORT="${BFF_HTTP_PORT:-9801}"

PASS=0
FAIL=0
SKIP=0

check() {
    local name="$1" result="$2" expected="$3"
    if echo "$result" | grep -q "$expected"; then
        echo "  [PASS] ${name}"
        PASS=$((PASS + 1))
    else
        echo "  [FAIL] ${name} — 实际: ${result:-<空>}"
        FAIL=$((FAIL + 1))
    fi
}

check_http() {
    local name="$1" url="$2" expected_code="${3:-200}"
    local code
    code=$(curl -s -o /dev/null -w '%{http_code}' --max-time 5 "$url" || true)
    check "$name" "$code" "$expected_code"
}

container_running() {
    local name="$1"
    [[ "$(docker inspect -f '{{.State.Running}}' "$name" 2>/dev/null || echo false)" == "true" ]]
}

echo "=========================================="
echo " mall 健康检查 - 环境: ${ENV}"
echo "=========================================="
echo "[中间件]"

MYSQL_ROOT_PW=$(grep '^MYSQL_ROOT_PASSWORD=' "$ENV_FILE" | cut -d= -f2-)
check "MySQL" \
    "$(docker exec mall-mysql-db mysql -uroot -p"$MYSQL_ROOT_PW" -e 'SELECT 1' 2>/dev/null)" \
    "1"

REDIS_PW=$(grep '^REDIS_PASSWORD=' "$ENV_FILE" | cut -d= -f2-)
check "Redis" \
    "$(docker exec mall-redis redis-cli -a "$REDIS_PW" ping 2>/dev/null)" \
    "PONG"

check "Nacos" \
    "$(curl -s --max-time 5 http://localhost:8848/nacos/actuator/health)" \
    '"status":"UP"'

check "RocketMQ NameServer" \
    "$(docker logs mall-rocketmq-namesrv 2>&1 | grep -c 'boot success')" \
    "[1-9]"

check "RocketMQ Broker" \
    "$(docker logs mall-rocketmq-broker 2>&1 | grep -c 'boot success')" \
    "[1-9]"

check_http "RocketMQ Dashboard" "http://localhost:9999/" "200"

ES_PW=$(grep '^ES_PASSWORD=' "$ENV_FILE" | cut -d= -f2-)
check "Elasticsearch" \
    "$(curl -s --max-time 5 -u "elastic:$ES_PW" http://localhost:9200/_cluster/health)" \
    '"status"'

check_http "Kibana" "http://localhost:5601/api/status" "200"

if container_running mall-filebeat; then
    echo "  [PASS] Filebeat 容器运行中"
    PASS=$((PASS + 1))
else
    echo "  [FAIL] Filebeat 容器未运行"
    FAIL=$((FAIL + 1))
fi

if container_running mall-dubbo-admin; then
    check_http "Dubbo Admin" "http://localhost:38080/" "200"
else
    echo "  [SKIP] Dubbo Admin 未启动（deploy.sh 加 --with-admin 可启动）"
    SKIP=$((SKIP + 1))
fi

echo "[应用]"
check_http "mall-product-provider :${PRODUCT_HTTP_PORT}" \
    "http://localhost:${PRODUCT_HTTP_PORT}/actuator/health" "200"
check_http "mall-user-provider :${USER_HTTP_PORT}" \
    "http://localhost:${USER_HTTP_PORT}/actuator/health" "200"
check_http "mall-inventory-provider :${INVENTORY_HTTP_PORT}" \
    "http://localhost:${INVENTORY_HTTP_PORT}/actuator/health" "200"
check_http "mall-order-provider :${ORDER_HTTP_PORT}" \
    "http://localhost:${ORDER_HTTP_PORT}/actuator/health" "200"
check_http "mall-auth :${AUTH_HTTP_PORT}" \
    "http://localhost:${AUTH_HTTP_PORT}/actuator/health" "200"
check_http "mall-bff-admin :${BFF_HTTP_PORT}" \
    "http://localhost:${BFF_HTTP_PORT}/actuator/health" "200"

echo ""
echo "=========================================="
echo " 结果: ${PASS} 通过, ${FAIL} 失败, ${SKIP} 跳过"
echo "=========================================="

[[ "$FAIL" -eq 0 ]] && exit 0 || exit 1
