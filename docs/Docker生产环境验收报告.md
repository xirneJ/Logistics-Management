# 智联物流管理平台 · Docker 生产环境验收报告

- 报告日期：2026-12-01
- 验收目标：验证 Docker Compose / 镜像构建 / Nginx 反代 / MySQL 初始化 / 部署脚本的真实可用性
- **总判定：容器运行时验收「未通过验证」——本机不具备 Docker，且无法安装（管理员权限被拒绝）。本报告不把任何未执行的项目标记为通过。**
- 已用等价手段完成的可验证项，均标注「已验证（非容器环境）」并给出真实命令与输出。

---

## 一、Docker 环境信息

| 检查 | 命令 | 实际输出 | 判定 |
|---|---|---|---|
| Docker CLI | `docker --version` | `无法将"docker"项识别为 cmdlet…` | 不存在 |
| Compose 插件 | `docker compose version` | 同上 | 不存在 |
| Podman | `podman --version` | 同上 | 不存在 |
| 相关服务 | `Get-Service *docker*,*com.docker*` | 无返回 | 无服务 |
| 安装目录 | `C:\Program Files\Docker`、`Rancher Desktop`、`Podman` | 均不存在 | 未安装 |

**为什么没装**：Docker Desktop / WSL2 / Hyper-V 安装均需管理员权限，本环境 `schtasks` 与防火墙操作均已被拒绝，无法提权；本机也没有可用的远程 Docker daemon。

**因此第三节（镜像构建）、第四节（容器启动）、第五节（容器状态）无法执行。**

---

## 二、Compose 配置静态校验（已执行）

由于无法运行 `docker compose config`（该命令需要 Docker CLI），改为对文件本身做结构化校验：

| 校验项 | 方法 | 结果 | 判定 |
|---|---|---|---|
| YAML 制表符（非法缩进） | 逐行正则检测 `\t` | `NO_TABS` | 通过 |
| 服务完整性 | 匹配顶层服务键 | `services=3`（mysql / backend / frontend） | 通过 |
| 端口暴露 | 统计 `ports:` 与 `expose:` | `ports=1`（仅 frontend）、`expose=2`（mysql、backend） | 通过 |
| 必填变量强制 | 统计 `:?` 语法 | `required_vars=4`（MYSQL_ROOT_PASSWORD、DB_PASSWORD ×2、JWT_SECRET） | 通过 |
| 启动顺序 | 统计 `condition: service_*` | `depends_conditions=2`（backend→mysql healthy、frontend→backend） | 通过 |
| 健康检查 | 统计 `healthcheck:` | `1`（mysql；backend/frontend 的 HEALTHCHECK 在各自 Dockerfile 内） | 通过 |
| 项目名 | 匹配 `^name:` | `logistics-platform` | 通过 |
| 端口映射语义 | 人工核对 | 3306/8080 仅 `expose`，无 宿主端口映射 | 通过 |

> 注意：这不是 `docker compose config` 的替代品，变量插值、schema 合法性仍需 Docker 环境验证。

---

## 三、镜像构建结果

**判定：未验证。** 未执行 `docker build`。

已执行的替代验证：

| 替代项 | 命令 | 实际输出 | 说明 |
|---|---|---|---|
| 前端镜像构建阶段（干净上下文） | 复制 `package.json`/`package-lock.json`/`tsconfig.json`/`vite.config.ts`/`index.html`/`src`/`.env.production` 到空目录后 `npm ci` → `npm run build` | `npm ci` 成功；`✓ built in 19.86s`；`BUILD_DONE`；`dist/index.html` 存在，`assets` 109 个文件 | 等价于 Dockerfile.frontend 的 build stage（不含容器层） |
| 产物接口基址 | 扫描 `dist/assets/*.js` | 存在 `"/api/v1"` 相对路径 | 生产走同域相对路径，符合 nginx 反代设计 |
| 硬编码地址 | 扫描 `http://localhost:8080` | 仅 1 处（错误提示文案），已在本轮移除 | 已修复 |
| 后端镜像构建阶段 | `mvn clean package -DskipTests` | `BUILD OK -> logistics-backend-1.0.0.jar (39.6 MB)`；JAR 内 `BOOT-INF/classes/static/index.html` 4323 字节 | 等价于 Dockerfile.backend 的 build stage |
| 基础镜像标签是否存在 | `curl https://registry.hub.docker.com/v2/repositories/...` | 全部 `000`（网络不可达 Docker Hub） | **无法验证** |

结论：构建**命令序列**已验证可跑通；`apt-get install curl`、镜像分层、最终镜像大小未验证。

---

## 四、容器运行状态

**判定：未验证。**

`docker compose ps` / `docker logs logistics-mysql|backend|frontend` 均未执行。

本机等价运行状态（**不是容器**）：

```
进程：java（jar 直跑）、mysqld、nginx
监听：8080 应用、3306 数据库（仅 127.0.0.1）、8088 Nginx
```

---

## 五、Nginx 代理测试（已执行，非容器环境）

方法：下载 nginx/1.27.5（Windows 官方包），**直接使用仓库中的 `deploy/nginx/nginx.conf`**，仅做 3 处与测试环境相关的替换（不改任何 location/proxy 逻辑），并按容器 `conf.d` 的 include 方式包一层 `http{}`：

```
server backend:8080;                  → server 127.0.0.1:8080;
root /usr/share/nginx/html;           → root D:/logistics-env/dist-test;
listen 80;                            → listen 8088;
```

### 5.1 语法校验

```
$ nginx -t -c nginx-wrap.conf
nginx: the configuration file ... syntax is ok
nginx: the configuration file ... test is successful
```

> 首次直接以 standalone 方式加载时报 `"upstream" directive is not allowed here`，原因是该文件被设计为容器内 `conf.d/*.conf`（位于 `http{}` 内）；按容器方式 include 后校验通过。**这不是配置缺陷。**

### 5.2 代理与路由测试

| 用例 | 命令 | 实际输出 | 判定 |
|---|---|---|---|
| 前端首页 | `GET :8088/` | `200` | 通过 |
| SPA 深链刷新 | `GET :8088/some/deep/route` | `200`（回 index.html） | 通过 |
| 静态资源 | `GET :8088/assets/index-*.js` | `200`，`Cache-Control: public, max-age=604800`，`Content-Type: application/javascript` | 通过 |
| 后端健康（经代理） | `GET :8088/api/v1/health` | `200` | 通过 |
| 健康检查短路径 | `GET :8088/healthz` | `200` | 通过 |
| 接口文档页 | `GET :8088/swagger-ui/index.html` | `200` | 通过 |
| OpenAPI JSON | `GET :8088/v3/api-docs` | `200` | 通过 |
| 登录（经代理） | `POST :8088/api/v1/auth/login` | `code=200`，`role=ADMIN` | 通过 |
| 鉴权访问订单 | `GET :8088/api/v1/orders?page=1&size=2` + Bearer | `200`，`total=21` | 通过 |
| 无 token 拦截 | `GET :8088/api/v1/orders` | `401` | 通过 |
| 业务接口批测 | tracking / vehicles / dashboard/overview / exceptions / transport-plans / logistics/nodes | 全部 `200` | 通过 |
| 后端宕机错误页 | 停掉后端进程后 `GET :8088/api/v1/health` | **HTTP 503**，`Content-Type: application/json`，body：`{"code":503,"message":"后端服务暂不可用，请稍后重试","data":null,"timestamp":"-"}` | 通过（非 HTML 错误页） |

---

## 六、数据库连接测试

| 项 | 方式 | 结果 | 判定 |
|---|---|---|---|
| 应用 → MySQL | 后端 `/api/v1/health` | `200`，`database=UP`，`databaseLatencyMs=0~1` | 已验证 |
| 数据库监听范围 | `Get-NetTCPConnection -LocalPort 3306` | `127.0.0.1`（不对局域网暴露） | 已验证 |
| 业务数据可读 | `GET /api/v1/orders` | `total=21` | 已验证 |
| 后端容器 → mysql 容器 | 需容器网络 | 未执行 | **未验证** |
| 初始化脚本首次执行 | 临时库 `logistics_verify` 空库导入 | 32 表 / 5 用户 / 20 订单 | 已验证（等价空库首启） |
| 初始化脚本重复执行 | 同一库再次导入 | 仍 32 表 / 5 用户 / 20 订单，无报错 | 已验证（无重复初始化） |

---

## 七、健康检查结果

| 场景 | 命令 | 实际输出 | 判定 |
|---|---|---|---|
| 正常 | `GET /api/v1/health` | `200`，`status=UP`，`database=UP` | 通过 |
| 数据库宕机 | 停 mysqld 后请求 | `503`，`status=DOWN`，`database=DOWN: timeout`，`databaseLatencyMs=2005` | 通过 |
| 宕机时前端可用 | 停 mysqld 后 `GET /` | `200` | 通过 |
| 数据库恢复 | 启 mysqld 后请求（不重启应用） | 自动恢复 `200` | 通过 |
| 容器 HEALTHCHECK 状态流转 | `docker inspect .State.Health` | 未执行 | **未验证** |

说明：健康接口的 2 秒探活上限已生效，可直接被 `curl -f` 类探针使用（非零退出码）。

---

## 八、故障恢复结果

| 场景 | 操作 | 结果 | 判定 |
|---|---|---|---|
| 后端重启 | 杀 java 进程 → 重新启动 | 26 秒后 `/api/v1/health` → `200`；经 Nginx `/api/v1/health` → `200` | 通过（本机等价） |
| 数据库宕机/恢复 | 停 mysqld → 启 mysqld | 期间健康 `503`；恢复后 `200`，应用未重启 | 通过 |
| Nginx 重启 | `nginx -s stop` → 重新启动 | 停止后 `000`；重启后 `200` | 通过 |
| 整套停机后重启 | 同时停止 java + mysqld + nginx，再按 MySQL→后端→Nginx 顺序启动 | 全部恢复；`NGINX=200`、`API_VIA_NGINX=200` | 通过（本机等价） |
| 容器 restart 策略 | `docker restart logistics-*` | 未执行 | **未验证** |

---

## 九、数据持久化结果

| 时点 | 订单 | 业务表 | 用户 |
|---|---|---|---|
| 整套服务停止前 | 21 | 32 | 5 |
| 重启并全部恢复后 | **21** | **32** | **5** |

结论：数据未丢失，未发生重复初始化（用户数、订单数、表数均未变化）。容器卷 `mysql-data` 的持久化行为本身**未验证**。

---

## 十、安全检查结果

| 检查项 | 方法 | 结果 | 判定 |
|---|---|---|---|
| 数据库端口暴露 | 宿主监听 + compose 静态检查 | 宿主仅 `127.0.0.1:3306`；compose 中 mysql 仅 `expose`，无 `ports` | 通过（容器侧未验证） |
| 后端端口暴露 | compose | 仅 `expose: 8080`，对外统一由 Nginx | 通过（容器侧未验证） |
| 生产 JWT 密钥 | 以 prod 启动且不注入 `JWT_SECRET` | `IllegalStateException [启动失败] 生产环境检测到默认 JWT 密钥…`，退出码 1 | 通过 |
| 生产 JWT 密钥（合法） | prod + 68 字节明文密钥 | 启动成功，`/api/v1/health` → 200 | 通过 |
| 生产数据库口令 | prod 且不注入 `DB_PASSWORD` | 启动中断，退出码 1，报 `Could not resolve placeholder 'DB_PASSWORD'` | 通过（快速失败，但提示来自 Spring，非友好文案） |
| 默认口令残留 | 检查 `application-prod.yml` | 已移除 `password` 的默认值（原为 `<已移除的默认口令>`） | 已修复 |
| 演示账号弱口令 | 检查 `init-data.sql` | `admin/user/courier01` 均为 `123456` | **存在风险，需上线前修改** |
| `.env` 入库风险 | 检查仓库 | `deploy/.env` 不存在，仅有 `.env.example`；`.gitignore`/`.dockerignore` 已排除 | 通过 |
| 前端产物泄密 | 扫描 `dist/assets/*.js` | 无 DB 口令、无 `JWT_SECRET`、无 `.env` 文件 | 通过 |
| 敏感信息硬编码 | 扫描 `src/` | 仅 1 处提示文案含 `localhost:8080`，已改为使用 `BASE_URL` | 已修复 |

---

## 十一、未通过项目与修复方案

| 编号 | 未通过项 | 原因 | 修复/后续动作 |
|---|---|---|---|
| D-1 | `docker compose config/build/up` | 本机无 Docker，无法提权安装 | 在具备 Docker 的机器执行：`cp deploy/.env.example deploy/.env` → 改三处密钥 → `bash deploy/scripts/deploy-cloud.sh` |
| D-2 | 三个容器运行状态与日志 | 同上 | 同上；`docker compose -f deploy/docker-compose.yml ps`、`docker logs logistics-*` |
| D-3 | 后端容器 → mysql 容器连通 | 同上 | 由部署脚本第 5 层校验自动覆盖（容器内 `curl /api/v1/health`） |
| D-4 | 容器 HEALTHCHECK 状态流转 | 同上 | `docker inspect -f '{{.State.Health.Status}}' logistics-backend` |
| D-5 | 基础镜像标签存在性 | Docker Hub API 网络不可达（`000`） | 构建时由 pull 结果确认 |
| D-6 | `bash -n deploy-cloud.sh` 语法校验 | 本机无 bash | 在 Linux/云服务器上执行；脚本已按六层校验设计，失败即 `exit 1` |
| D-7 | HTTPS 证书链路 | 无域名与证书 | 挂载证书后启用 `nginx.conf` 内 443 配置 |
| D-8 | 演示账号弱口令 | 项目默认演示账号 | 上线前修改 `sys_user` 密码（BCrypt 重新生成） |

**需要在 Docker 机器上执行的最小验收命令集：**

```bash
cp deploy/.env.example deploy/.env      # 修改 MYSQL_ROOT_PASSWORD / DB_PASSWORD / JWT_SECRET
docker compose --env-file deploy/.env -f deploy/docker-compose.yml config
docker compose --env-file deploy/.env -f deploy/docker-compose.yml build --no-cache
bash deploy/scripts/deploy-cloud.sh
docker compose -f deploy/docker-compose.yml ps
docker logs --tail 50 logistics-mysql
docker logs --tail 50 logistics-backend
docker inspect -f '{{.State.Health.Status}}' logistics-backend
curl -fsS http://127.0.0.1/api/v1/health
curl -fsS -o /dev/null -w '%{http_code}\n' http://127.0.0.1/
```

---

## 十二、本轮（第二阶段）实际改动

代码/配置层面只做了最小必要修改，未触碰业务逻辑与前端样式：

| 文件 | 改动 | 原因 |
|---|---|---|
| `backend/src/main/resources/application-prod.yml` | `password: ${DB_PASSWORD:<已移除的默认口令>}` → `${DB_PASSWORD}`；`DB_PORT` 支持环境变量 | 生产环境不得使用默认数据库口令 |
| `backend/.../config/StartupGuard.java` | 增加数据库账号/口令校验（含"占位符未解析"检测） | 生产启动护栏补齐数据库维度 |
| `src/api/request.ts` | 错误提示 `（默认 http://localhost:8080）` → `（${BASE_URL}）` | 生产域名下提示误导 |

新增文档：本报告。其余文件未改动。

---

## 十三、结论

1. **可以在 Docker 环境执行的验收项，本报告一项都没有伪造**：第 3/4/5/7（部分）/8（容器部分）/9（容器卷）均标记为「未验证」。
2. **Nginx 层已用真实 nginx 1.27.5 加载仓库中的同一份配置完成验证**，包含 SPA 回退、静态资源缓存头、`/api` 反代、Swagger 透传、`/healthz`、以及后端宕机时的 JSON 503 错误页。
3. **应用与数据库层（健康语义、故障自愈、数据持久化、初始化幂等、安全护栏）已在真实 MySQL 8.0.27 上验证通过**。
4. 剩余风险集中在容器编排运行时（镜像构建、容器网络、卷持久化、HEALTHCHECK），需在任意一台装有 Docker 的机器上执行第十一节命令集，预计 10 分钟内可完成闭环验收。
