# 银犁冷链智脑 · 智能物流管理平台

[![CI](https://github.com/xirneJ/Logistics-Management/actions/workflows/ci.yml/badge.svg)](https://github.com/xirneJ/Logistics-Management/actions/workflows/ci.yml)

前后端分离的综合智能物流管理平台，覆盖智能调度、物流实时追踪、用户自主选车、异常预警、数据驾驶舱、温控监测与运营分析。

> GitHub 仓库用于托管源码和 CI。由于本项目包含 Spring Boot 后端与 MySQL，GitHub Pages 无法直接运行完整系统；正式访问需要部署到 Docker 主机或云服务器。

## 技术栈

| 模块 | 技术 |
|---|---|
| 前端 | Vue 3, Vite 6, TypeScript, Element Plus, ECharts, Three.js |
| 后端 | Java 17, Spring Boot 3.2, Spring Security, JWT, MyBatis-Plus, SpringDoc |
| 数据库 | MySQL 8.0，32 张业务表，utf8mb4 |
| 部署 | Docker Compose, Nginx，Windows 单机/局域网启动脚本 |

## 目录结构

```text
.
├── src/                        前端源码
├── backend/                    Spring Boot 后端
│   ├── src/main/java/          控制器、服务、实体与安全配置
│   └── src/main/resources/     应用配置（构建时生成 static/）
├── database/
│   ├── schema.sql              32 张业务表建表脚本
│   └── init-data.sql           可重复执行的演示数据
├── deploy/
│   ├── docker-compose.yml      MySQL + Backend + Nginx
│   ├── docker/                 Dockerfile
│   ├── nginx/                  Nginx 反向代理配置
│   ├── scripts/                构建、启动、备份与恢复脚本
│   └── .env.example            部署环境变量模板
├── docs/                       API、联调、测试与部署文档
├── public/                     静态资源
├── package.json
└── README.md
```

## 快速开始

### 方式一：Docker 部署（推荐）

前置要求：Docker 24+、Docker Compose v2。

```bash
git clone https://github.com/xirneJ/Logistics-Management.git
cd Logistics-Management

cp deploy/.env.example deploy/.env
# 编辑 deploy/.env，至少修改 MYSQL_ROOT_PASSWORD、DB_PASSWORD 和 JWT_SECRET

bash deploy/scripts/deploy-cloud.sh
```

部署脚本会依次检查环境变量、Compose 配置、镜像构建、MySQL 健康状态、后端健康接口、Nginx 页面和 JWT 鉴权。成功后访问：

- 站点：`http://<服务器IP>/`
- 健康检查：`http://<服务器IP>/api/v1/health`
- 接口文档：`http://<服务器IP>/swagger-ui/index.html`

### 方式二：本地前端开发

前置要求：Node.js 20+。

```bash
npm ci
npm run dev
```

开发地址：`http://localhost:5173`。Vite 会把 `/api` 代理到 `http://localhost:8080`，可通过 `VITE_API_TARGET` 修改后端地址。

### 方式三：本地后端开发

前置要求：JDK 17+、Maven 3.9+、MySQL 8.0。

```powershell
$env:DB_HOST = '127.0.0.1'
$env:DB_PORT = '3306'
$env:DB_NAME = 'logistics_platform'
$env:DB_USER = 'logistics'
$env:DB_PASSWORD = 'your-database-password'
$env:JWT_SECRET = 'replace-with-a-random-secret-at-least-32-bytes'

cd backend
mvn spring-boot:run
```

数据库初始化：

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p logistics_platform < database/init-data.sql
```

### 方式四：Windows 单机/局域网

1. 准备 JDK 17、Maven、MySQL，并将工具目录放入 `LOGISTICS_ENV_DIR`（默认 `D:\logistics-env`）。
2. 设置数据库口令：

```powershell
$env:LOGISTICS_ENV_DIR = 'D:\logistics-env'
$env:DB_PASSWORD = 'your-database-password'
```

3. 双击 `部署与启动.bat` 构建并启动，或双击 `启动服务器.bat` 启动已有构建。
4. 访问 `http://localhost:8080/#/login`。

未设置 `JWT_SECRET` 时，本地启动脚本会生成临时开发密钥；正式部署必须通过环境变量或 `deploy/.env` 提供固定强密钥。

## 演示账号

| 账号 | 密码 | 角色 |
|---|---|---|
| `admin` | `123456` | 管理员 |
| `user` | `123456` | 普通用户 |
| `courier01` | `123456` | 快递员 |

演示账号仅用于本地体验。对公网开放前必须修改默认账号密码，并关闭生产环境的模拟调度。

## 环境变量

| 变量 | 必填 | 说明 |
|---|---|---|
| `DB_HOST` | 是 | MySQL 主机 |
| `DB_PORT` | 是 | MySQL 端口，默认 3306 |
| `DB_NAME` | 是 | 数据库名，默认 `logistics_platform` |
| `DB_USER` | 是 | 数据库用户 |
| `DB_PASSWORD` | 是 | 数据库密码，不提供仓库默认值 |
| `JWT_SECRET` | 是 | JWT 密钥，至少 32 字节 |
| `CORS_ORIGINS` | 建议 | 生产环境前端域名，禁止使用过宽的来源 |
| `SIM_ENABLED` | 否 | 是否启用演示数据模拟，生产环境应为 `false` |
| `WEB_PORT` | 否 | Nginx 对外端口，默认 80 |

## 构建与验证

```bash
npm ci
npm run typecheck
npm run build

cd backend
mvn -B -ntp test
mvn -B -ntp -DskipTests package
```

GitHub Actions 会在每次推送到 `main` 或创建 Pull Request 时自动执行前端构建和后端测试。

## 数据安全

- `schema.sql` 仅使用 `CREATE TABLE IF NOT EXISTS`，不会删除已有表。
- `init-data.sql` 使用 `INSERT IGNORE`，可重复执行。
- MySQL 在 Docker 网络中不暴露宿主机端口。
- `.env`、数据库备份、日志、构建产物、测试截图和 `cloudflared.exe` 不进入 Git 仓库。
- 任何曾公开过的密钥都应立即轮换，不能仅依赖从最新提交中删除。

## 文档

| 文档 | 内容 |
|---|---|
| [`docs/API.md`](docs/API.md) | 接口清单与权限说明 |
| [`docs/前端接口映射.md`](docs/前端接口映射.md) | 页面与接口对应关系 |
| [`docs/测试报告.md`](docs/测试报告.md) | 接口、权限与端到端测试结果 |
| [`docs/部署修复报告.md`](docs/部署修复报告.md) | 部署问题与修复记录 |
| [`docs/Docker生产环境验收报告.md`](docs/Docker生产环境验收报告.md) | Docker 验收结果 |

## 仓库

- GitHub：<https://github.com/xirneJ/Logistics-Management>
- 默认分支：`main`
