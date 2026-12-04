# 接口文档

- 前缀：`/api/v1`（服务端 context-path 为 `/api`）
- 认证：`Authorization: Bearer <token>`
- 统一响应：`{ "code": 200, "message": "success", "data": ..., "timestamp": "2026-11-28T10:00:00" }`
- 在线文档：http://localhost:8080/api/swagger-ui.html

## 1. 认证 `/v1/auth`

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| POST | /auth/register | 公开 | 注册普通用户 |
| POST | /auth/login | 公开 | 登录，返回 token + 用户信息 + 角色 |
| POST | /auth/logout | 登录 | 退出（无状态，前端丢弃 token） |
| GET | /auth/profile | 登录 | 当前用户资料（手机号脱敏） |
| PUT | /auth/profile | 登录 | 修改资料 |
| PUT | /auth/password | 登录 | 修改密码（校验原密码） |

登录失败 5 次锁定 15 分钟（`logistics.security.login-fail-limit`）。

## 2. 订单 `/v1/orders`

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | /orders | 登录 | 分页：page/size/status/keyword/warehouseId/startDate/endDate |
| GET | /orders/{id} | 本人/管理员/任务快递员 | 详情 |
| POST | /orders | USER/ADMIN | 创建订单（快递员禁止） |
| PUT | /orders/{id} | 本人/管理员 | 修改（已签收禁止） |
| DELETE | /orders/{id} | 本人/管理员 | 取消订单 |
| PUT | /orders/{id}/status | 登录 | 状态流转（严格状态机校验） |
| GET | /orders/tracking/{trackingNo} | 登录 | 按运单号查订单 |
| GET | /orders/status-options | 登录 | 状态字典 |
| POST | /orders/{id}/approve | ADMIN/USER | 审核通过 |

状态机：待审核→已审核→拣货中→待出库→运输中→已签收；异常可回运输中；已签收/已取消为终态。

## 3. 追踪 `/v1/tracking`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /tracking/{trackingNo} | 物流详情（状态、当前节点、ETA、车辆、快递员、节点列表） |
| GET | /tracking/{trackingNo}/timeline | 仅时间轴 |
| GET | /tracking/{trackingNo}/location | 当前位置（模拟坐标，标注 dataSource） |

## 4. 车辆与推荐 `/v1/vehicles`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /vehicles | 车型列表（5 种） |
| GET | /vehicles/fleet | 车队实车（可按 status 过滤） |
| GET | /vehicles/{key} | 车型详情 |
| POST | /vehicles/recommend | 智能推荐：返回 recommended + candidates（评分/风险/价格/理由） |
| POST | /vehicles/select | 校验用户自选车辆；可选保存方案、生成订单 |

`recommend` 响应关键字段：`recommended.riskScore`(2-99)、`riskLevel`(low/medium/high)、`matchScore`(加权综合分)、`reasons[]`、`feasible/rejectReason`。

## 5. 运输方案 `/v1/transport-plans`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /transport-plans | 我的方案（按用户隔离） |
| GET | /transport-plans/{id} | 详情（越权返回 403） |
| POST | /transport-plans | 创建 |
| PUT | /transport-plans/{id} | 修改 |
| DELETE | /transport-plans/{id} | 删除 |
| POST | /transport-plans/{id}/use | 再次使用（使用次数+1） |

## 6. 快递员 `/v1/couriers`

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | /couriers | 登录 | 列表（keyword/status） |
| GET | /couriers/{id} | 登录 | 详情（含任务） |
| GET | /couriers/{id}/tasks | 登录 | 指定快递员任务 |
| GET | /couriers/me/tasks | COURIER | 我的任务 |
| GET | /couriers/me/stats | COURIER | 我的工作量 |
| PUT | /couriers/tasks/{taskId}/status | COURIER/ADMIN | 更新任务状态（配送中/已签收/已取消） |
| POST | /couriers | ADMIN | 新增快递员 |
| PUT | /couriers/{id} | ADMIN | 修改 |
| DELETE | /couriers/{id} | ADMIN | 删除（有在途任务时拒绝） |
| POST | /couriers/tasks | 登录 | 创建配送任务 |

签收级联：任务→订单状态已签收、`signed_at`、电子回单生成、快递员工作量+1。

## 7. 物流节点 `/v1/logistics`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /logistics/nodes | 节点列表（type/status/city） |
| GET | /logistics/nodes/{id} | 详情 |
| POST/PUT/DELETE | /logistics/nodes | 管理员维护 |
| GET | /logistics/routes | 干线线路 |
| GET | /logistics/vehicles | 车辆/快递员位置（模拟坐标） |
| GET | /logistics/nodes/load-stats | 负载统计 |

## 8. 异常 `/v1/exceptions`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /exceptions | 列表：types(逗号分隔)/status/level/keyword，高风险优先 |
| GET | /exceptions/{id} | 详情（含处理记录） |
| POST | /exceptions | 创建 |
| PUT | /exceptions/{id}/handle | action=assign/start/finish/reopen |
| GET | /exceptions/stats | 按类型/等级/状态统计 |

## 9. 驾驶舱 `/v1/dashboard`

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /dashboard/overview | 全量指标（订单、车辆、快递员、完成率、平均时效、节点负载） |
| GET | /dashboard/kpis | KPI 卡片 |
| GET | /dashboard/trends?days=7 | 趋势（新增/签收/异常） |
| GET | /dashboard/distribution | 分布（状态/异常类型/车型/节点负载/方案车型/温区） |

## 10. AI 助手 `/v1/assistant`

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /assistant/chat | body: `{ question, trackingNo? }`，返回 answer/suggestions/dataRefs/mode |

规则覆盖：物流位置、预计送达、推荐理由、破损风险、当前异常、延迟处理、车型区别、方案建议。

## 11. 支撑域 `/v1`

`/warehouses`、`/customers`、`/goods`、`/batches`、`/stocks`（+`/{id}/adjust`）、`/slots`、`/work-orders`（+`/{id}/advance`）、`/docks`（+`/{id}/arrive|finish`）、`/energy/devices`（+`/{id}/toggle`）、`/energy/tips`（+`/{id}/done`）、`/pickups`（+`/{id}/status`）、`/receipts`、`/ratings`、`/notices`

## 12. 平台管理 `/v1/admin`（仅 ADMIN）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /admin/users | 用户列表（含角色） |
| PUT | /admin/users/{id}/status?status=1 | 启用/停用 |
| GET | /admin/logs?limit=100 | 操作日志 |
| GET | /admin/simulate/status | 模拟调度状态 |
| POST | /admin/simulate/step | 手动推进一次 |
| POST | /admin/simulate/toggle?running=true | 启停模拟 |
| GET | /admin/configs | 系统参数 |
| PUT | /admin/configs/{key}?value=... | 更新参数 |

## 13. 健康检查

`GET /v1/health` → `{ status, database, simulateEnabled, time }`（公开）
