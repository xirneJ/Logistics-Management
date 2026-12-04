#!/usr/bin/env bash
# 智联物流管理平台 · 云服务器部署（分层校验，失败即退出非零）
# 用法：bash deploy/scripts/deploy-cloud.sh [--no-cache]
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

COMPOSE="docker compose --env-file deploy/.env -f deploy/docker-compose.yml"
NO_CACHE=""
[[ "${1:-}" == "--no-cache" ]] && NO_CACHE="--no-cache"
WEB_PORT="${WEB_PORT:-80}"

red()   { printf '\033[31m%s\033[0m\n' "$*"; }
green() { printf '\033[32m%s\033[0m\n' "$*"; }
cyan()  { printf '\033[36m%s\033[0m\n' "$*"; }
fail()  { red "[FAIL] $*"; exit 1; }

# ---------------- 0. 预检 ----------------
cyan "[0/6] 环境预检"
command -v docker >/dev/null 2>&1 || fail "未安装 Docker：curl -fsSL https://get.docker.com | sh"
docker compose version >/dev/null 2>&1 || fail "未安装 docker compose v2 插件"
[[ -f deploy/.env ]] || fail "缺少 deploy/.env（先执行 cp deploy/.env.example deploy/.env 并修改）"

set -a; source deploy/.env; set +a
[[ -n "${JWT_SECRET:-}" ]] || fail "deploy/.env 未设置 JWT_SECRET"
[[ ${#JWT_SECRET} -ge 32 ]] || fail "JWT_SECRET 长度不足 32（当前 ${#JWT_SECRET}）"
[[ -n "${DB_PASSWORD:-}" ]] || fail "deploy/.env 未设置 DB_PASSWORD"
[[ -n "${MYSQL_ROOT_PASSWORD:-}" ]] || fail "deploy/.env 未设置 MYSQL_ROOT_PASSWORD"
[[ "$JWT_SECRET" != *"please-replace"* ]] || fail "JWT_SECRET 仍是模板值，请更换"
WEB_PORT="${WEB_PORT:-80}"
green "  预检通过"

# ---------------- 1. 编排校验 ----------------
cyan "[1/6] 校验 docker-compose 配置"
$COMPOSE config >/dev/null || fail "docker-compose.yml 解析失败"
green "  配置合法"

# ---------------- 2. 构建 ----------------
cyan "[2/6] 构建镜像${NO_CACHE:+（不使用缓存）}"
$COMPOSE build $NO_CACHE || fail "镜像构建失败"
green "  镜像构建完成"

# ---------------- 3. 启动 ----------------
cyan "[3/6] 启动容器"
$COMPOSE up -d || fail "容器启动失败"
sleep 3
$COMPOSE ps

# ---------------- 4. MySQL ----------------
cyan "[4/6] 检查 MySQL"
DB_OK=0
for i in $(seq 1 40); do
  STATE=$(docker inspect -f '{{.State.Health.Status}}' logistics-mysql 2>/dev/null || echo "starting")
  if [[ "$STATE" == "healthy" ]]; then DB_OK=1; break; fi
  sleep 3
done
[[ $DB_OK -eq 1 ]] || { docker logs --tail 40 logistics-mysql; fail "MySQL 未通过健康检查"; }
TABLE_CNT=$(docker exec logistics-mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=\"'"${DB_NAME:-logistics_platform}"'\""' 2>/dev/null | tr -d '\r')
green "  MySQL healthy，业务表数量: ${TABLE_CNT:-unknown}"
[[ "${TABLE_CNT:-0}" -ge 30 ]] || fail "业务表未正确初始化（期望 32 张，实际 ${TABLE_CNT:-0}）"

# ---------------- 5. 后端 ----------------
cyan "[5/6] 检查后端容器与健康接口"
APP_OK=0
for i in $(seq 1 40); do
  if docker exec logistics-backend curl -fsS http://127.0.0.1:8080/api/v1/health >/dev/null 2>&1; then APP_OK=1; break; fi
  sleep 3
done
[[ $APP_OK -eq 1 ]] || { docker logs --tail 60 logistics-backend; fail "后端健康检查失败（可能数据库连接或 JWT 配置问题）"; }
green "  后端 /api/v1/health 返回 200"

# ---------------- 6. Nginx 与联调 ----------------
cyan "[6/6] 检查 Nginx 与端到端接口"
for i in $(seq 1 20); do
  if curl -fsS -o /dev/null "http://127.0.0.1:${WEB_PORT}/"; then break; fi
  sleep 2
done
curl -fsS -o /dev/null "http://127.0.0.1:${WEB_PORT}/" || fail "前端首页不可访问"
curl -fsS -o /dev/null "http://127.0.0.1:${WEB_PORT}/api/v1/health" || fail "经 Nginx 的 /api/v1/health 不可用"

LOGIN=$(curl -fsS -X POST "http://127.0.0.1:${WEB_PORT}/api/v1/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"123456"}' || true)
echo "$LOGIN" | grep -q '"code":200' || fail "登录接口异常：$LOGIN"

TOKEN=$(echo "$LOGIN" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
[[ -n "$TOKEN" ]] || fail "登录未返回 token"
curl -fsS -o /dev/null -H "Authorization: Bearer $TOKEN" "http://127.0.0.1:${WEB_PORT}/api/v1/orders?page=1&size=1" \
  || fail "订单接口鉴权访问失败"
curl -fsS -o /dev/null "http://127.0.0.1:${WEB_PORT}/api/v1/orders" && fail "未带 token 竟能访问订单接口（鉴权失效）" || true

green "  前端 / API / 鉴权 全部通过"
echo
green "部署完成"
echo "  站点      : http://<服务器IP>:${WEB_PORT}/"
echo "  接口健康  : http://<服务器IP>:${WEB_PORT}/api/v1/health"
echo "  接口文档  : http://<服务器IP>:${WEB_PORT}/swagger-ui/index.html"
echo "  日志      : docker logs -f logistics-backend"
echo "  备份      : docker exec logistics-mysql sh -c 'exec mysqldump -uroot -p\"\$MYSQL_ROOT_PASSWORD\" ${DB_NAME:-logistics_platform}' > backup.sql"
exit 0
