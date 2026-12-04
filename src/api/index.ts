/**
 * 后端接口封装（与 Spring Boot /api/v1 一一对应）
 * 页面只调用本层，不直接使用 fetch。
 */
import { http, type PageData } from './request'

export interface LoginResult {
  token: string
  tokenType: string
  expiresIn: number
  user: ServerUser
}

export interface ServerUser {
  id: number
  username: string
  realName: string
  phone: string
  phoneRaw?: string
  email?: string
  dept?: string
  roles: string[]
  status: number
  lastLoginAt?: string
}

export interface ServerOrder {
  id: string
  orderNo: string
  trackingNo: string
  userId: number
  customerId?: string
  customerName?: string
  goodsName: string
  category: string
  weightKg: number
  volumeM3: number
  quantity: number
  unit: string
  goodsValue?: number
  fragility: string
  tempZone: string
  senderName?: string
  senderPhone?: string
  fromAddress?: string
  receiverName?: string
  receiverPhone?: string
  toAddress?: string
  fromCity?: string
  toCity?: string
  warehouseId?: string
  vehicleId?: string
  vehicleKey?: string
  courierId?: string
  status: string
  deliveryStatus: string
  amount: number
  urgency: string
  appointTime?: string
  eta?: string
  signedAt?: string
  remark?: string
  /** 逗号分隔的批次编号（数据库 batch_ids 原样返回） */
  batchIds?: string
  goodsId?: string
  createTime: string
  updateTime: string
}

export interface TrackNodeVo {
  time: string
  title: string
  desc: string
  done: boolean
  icon: string
}

export interface TrackDetailVo {
  code: string
  company: string
  status: string
  statusKey: string
  current: string
  eta: string
  sender: string
  receiver: string
  weight: string
  progress: number
  orderId: string
  vehicle?: { id: string; plate: string; model: string; tempRange?: string; status: string }
  courier?: { id: string; name: string; phone: string; status: string }
  warehouse?: string
  nodes: TrackNodeVo[]
  dataSource: string
  dataSourceNote: string
}

export interface RecommendItem {
  vehicleKey: string
  name: string
  emoji: string
  loadTon: number
  spaceM3: number
  safetyStars: number
  shockLevel: string
  independentCabin: number
  refrigerated: number
  tempRange?: string
  special: string
  description: string
  badge?: string
  price: number
  estimatedHours: number
  riskScore: number
  riskLevel: 'low' | 'medium' | 'high'
  matchScore: number
  available: boolean
  feasible: boolean
  rejectReason?: string
  isRecommended: boolean
  reasons: string[]
}

export interface RecommendVo {
  recommended: RecommendItem
  candidates: RecommendItem[]
  weights: Record<string, number>
  goodsSnapshot: Record<string, unknown>
  route: Record<string, unknown>
  ruleNote: string
}

export interface TransportPlanVo {
  id: string
  userId: number
  name: string
  vehicleKey: string
  cargoType: string
  fragility: string
  weightKg: number
  fromCity?: string
  toCity?: string
  price: number
  estimatedHours: number
  useCount: number
  note?: string
  orderId?: string
  createTime: string
}

export interface CourierVo {
  id: string
  workNo: string
  name: string
  phone: string
  phoneRaw: string
  area: string
  vehicleId?: string
  status: string
  todayCount: number
  finished: number
  finishRate: number
  rating: number
  lng: number
  lat: number
  routeFrom?: string
  routeTo?: string
  note?: string
  joinedAt?: string
  tasks?: CourierTaskVo[]
}

export interface CourierTaskVo {
  id: string
  taskNo: string
  orderId: string
  courierId?: string
  vehicleId?: string
  status: string
  fromAddress?: string
  toAddress?: string
  appointTime?: string
  startedAt?: string
  signedAt?: string
  createdAt?: string
  goodsName?: string
  tempZone?: string
  urgency?: string
  receiverName?: string
  receiverPhone?: string
  trackingNo?: string
}

export interface LogisticsNodeVo {
  id: string
  code: string
  name: string
  type: string
  status: string
  lng: number
  lat: number
  area: string
  address?: string
  manager?: string
  phone?: string
  vehicles: number
  orders: number
  loadRate: number
  capacity: number
}

export interface ExceptionVo {
  id: string
  code: string
  type: string
  level: string
  status: string
  orderId?: string
  batchId?: string
  vehicleId?: string
  warehouseId?: string
  customer?: string
  courier?: string
  location?: string
  time: string
  desc?: string
  description?: string
  suggestion?: string
  owner?: string
  progress: number
  logs?: Array<{ id: number; step: string; operator: string; note: string; createdAt: string }>
}

export interface DashboardOverview {
  totalOrders: number
  todayOrders: number
  pendingOrders: number
  shippingOrders: number
  completedOrders: number
  cancelledOrders: number
  abnormalOrders: number
  exceptionOrders: number
  totalVehicles: number
  availableVehicles: number
  /** status = delivering 的车辆数（在途） */
  deliveringVehicles: number
  totalCouriers: number
  onlineCouriers: number
  todayDelivered: number
  todaySignedOrders: number
  completionRate: number
  avgDeliveryHours: number
  avgAmount: number
  nodeAvgLoad: number
  vehicleUtilization: number
}

// ---------------- 认证 ----------------
export const authApi = {
  login: (username: string, password: string) =>
    http.post<LoginResult>('/auth/login', { username, password }, { skipAuthRedirect: true }),
  register: (body: Record<string, unknown>) => http.post<ServerUser>('/auth/register', body),
  profile: () => http.get<ServerUser>('/auth/profile'),
  updateProfile: (body: Record<string, unknown>) => http.put<ServerUser>('/auth/profile', body),
  changePassword: (oldPassword: string, newPassword: string) =>
    http.put<void>('/auth/password', { oldPassword, newPassword }),
  logout: () => http.post<void>('/auth/logout')
}

// ---------------- 订单 ----------------
export const orderApi = {
  page: (params: Record<string, unknown>) => http.get<PageData<ServerOrder>>('/orders', params),
  detail: (id: string) => http.get<ServerOrder>(`/orders/${id}`),
  create: (body: Record<string, unknown>) => http.post<ServerOrder>('/orders', body),
  update: (id: string, body: Record<string, unknown>) => http.put<ServerOrder>(`/orders/${id}`, body),
  cancel: (id: string, reason?: string) => http.del<void>(`/orders/${id}`, { reason }),
  changeStatus: (id: string, status: string, remark?: string) =>
    http.put<ServerOrder>(`/orders/${id}/status`, { status, remark }),
  approve: (id: string) => http.post<ServerOrder>(`/orders/${id}/approve`)
}

// ---------------- 追踪 ----------------
export const trackingApi = {
  detail: (trackingNo: string) => http.get<TrackDetailVo>(`/tracking/${trackingNo}`),
  timeline: (trackingNo: string) => http.get<TrackNodeVo[]>(`/tracking/${trackingNo}/timeline`),
  location: (trackingNo: string) => http.get<Record<string, unknown>>(`/tracking/${trackingNo}/location`)
}

// ---------------- 车辆 / 推荐 ----------------
export const vehicleApi = {
  models: () => http.get<RecommendItem[]>('/vehicles'),
  fleet: (status?: string) => http.get<Record<string, unknown>[]>('/vehicles/fleet', { status }),
  recommend: (body: Record<string, unknown>) => http.post<RecommendVo>('/vehicles/recommend', body),
  select: (body: Record<string, unknown>) =>
    http.post<{ validation: Record<string, unknown>; plan?: TransportPlanVo; order?: ServerOrder }>(
      '/vehicles/select',
      body
    )
}

// ---------------- 运输方案 ----------------
export const planApi = {
  list: () => http.get<TransportPlanVo[]>('/transport-plans'),
  detail: (id: string) => http.get<TransportPlanVo>(`/transport-plans/${id}`),
  create: (body: Record<string, unknown>) => http.post<TransportPlanVo>('/transport-plans', body),
  update: (id: string, body: Record<string, unknown>) => http.put<TransportPlanVo>(`/transport-plans/${id}`, body),
  remove: (id: string) => http.del<void>(`/transport-plans/${id}`),
  use: (id: string) => http.post<{ plan: TransportPlanVo; useCount: number }>(`/transport-plans/${id}/use`)
}

// ---------------- 快递员 ----------------
export const courierApi = {
  list: (params?: Record<string, unknown>) => http.get<CourierVo[]>('/couriers', params),
  detail: (id: string) => http.get<CourierVo>(`/couriers/${id}`),
  tasks: (id: string) => http.get<CourierTaskVo[]>(`/couriers/${id}/tasks`),
  myTasks: () => http.get<CourierTaskVo[]>('/couriers/me/tasks'),
  myStats: () => http.get<Record<string, unknown>>('/couriers/me/stats'),
  updateTaskStatus: (taskId: string, status: string, remark?: string) =>
    http.put<{ task: CourierTaskVo }>(`/couriers/tasks/${taskId}/status`, undefined, { query: { status, remark } }),
  createTask: (body: Record<string, unknown>) => http.post<CourierTaskVo>('/couriers/tasks', body)
}

// ---------------- 物流节点 ----------------
export const nodeApi = {
  list: (params?: Record<string, unknown>) => http.get<LogisticsNodeVo[]>('/logistics/nodes', params),
  detail: (id: string) => http.get<LogisticsNodeVo>(`/logistics/nodes/${id}`),
  routes: (params?: Record<string, unknown>) => http.get<Record<string, unknown>[]>('/logistics/routes', params),
  vehicles: () => http.get<Record<string, unknown>[]>('/logistics/vehicles'),
  loadStats: () => http.get<Record<string, unknown>>('/logistics/nodes/load-stats')
}

// ---------------- 异常 ----------------
export const exceptionApi = {
  list: (params?: Record<string, unknown>) => http.get<ExceptionVo[]>('/exceptions', params),
  detail: (id: string) => http.get<ExceptionVo>(`/exceptions/${id}`),
  create: (body: Record<string, unknown>) => http.post<ExceptionVo>('/exceptions', body),
  handle: (id: string, body: Record<string, unknown>) => http.put<ExceptionVo>(`/exceptions/${id}/handle`, body),
  stats: () => http.get<Record<string, unknown>>('/exceptions/stats')
}

// ---------------- 驾驶舱 ----------------
export const dashboardApi = {
  overview: () => http.get<DashboardOverview>('/dashboard/overview'),
  kpis: () => http.get<Record<string, { value: number; label: string; unit: string }>>('/dashboard/kpis'),
  trends: (days = 7) => http.get<Record<string, unknown>>('/dashboard/trends', { days }),
  distribution: () => http.get<Record<string, Array<Record<string, unknown>>>>('/dashboard/distribution')
}

// ---------------- AI 助手 ----------------
export const assistantApi = {
  chat: (question: string, trackingNo?: string) =>
    http.post<{ answer: string; suggestions: string[]; dataRefs: unknown[]; mode: string }>('/assistant/chat', {
      question,
      trackingNo
    })
}

// ---------------- 支撑域 ----------------
export const supportApi = {
  warehouses: () => http.get<Record<string, unknown>[]>('/warehouses'),
  customers: (keyword?: string) => http.get<Record<string, unknown>[]>('/customers', { keyword }),
  goods: () => http.get<Record<string, unknown>[]>('/goods'),
  batches: (warehouseId?: string) => http.get<Record<string, unknown>[]>('/batches', { warehouseId }),
  stocks: (params?: Record<string, unknown>) => http.get<Record<string, unknown>[]>('/stocks', params),
  adjustStock: (id: string, delta: number, reason?: string) =>
    http.put<Record<string, unknown>>(`/stocks/${id}/adjust`, { delta, reason }),
  slots: (warehouseId?: string) => http.get<Record<string, unknown>[]>('/slots', { warehouseId }),
  workOrders: (params?: Record<string, unknown>) => http.get<Record<string, unknown>[]>('/work-orders', params),
  advanceWork: (id: string) => http.put<Record<string, unknown>>(`/work-orders/${id}/advance`),
  docks: () => http.get<Record<string, unknown>[]>('/docks'),
  dockAction: (id: string, action: 'arrive' | 'finish') =>
    http.put<Record<string, unknown>>(`/docks/${id}/${action}`),
  devices: () => http.get<Record<string, unknown>[]>('/energy/devices'),
  toggleDevice: (id: string) => http.put<Record<string, unknown>>(`/energy/devices/${id}/toggle`),
  tips: () => http.get<Record<string, unknown>[]>('/energy/tips'),
  tipDone: (id: string) => http.put<Record<string, unknown>>(`/energy/tips/${id}/done`),
  pickups: () => http.get<Record<string, unknown>[]>('/pickups'),
  createPickup: (body: Record<string, unknown>) => http.post<Record<string, unknown>>('/pickups', body),
  pickupStatus: (id: string, status: string) =>
    http.put<Record<string, unknown>>(`/pickups/${id}/status`, undefined, { query: { status } }),
  receipts: () => http.get<Record<string, unknown>[]>('/receipts'),
  ratings: () => http.get<Record<string, unknown>[]>('/ratings'),
  createRating: (body: Record<string, unknown>) => http.post<Record<string, unknown>>('/ratings', body),
  notices: () => http.get<Record<string, unknown>[]>('/notices'),
  readNotice: (id: string) => http.put<Record<string, unknown>>(`/notices/${id}/read`)
}

// ---------------- 温控记录 ----------------
export interface TempPointVo {
  time: string
  temp: number
  abnormal: boolean
}

export interface TempRecordVo {
  id: string
  targetType: 'order' | 'batch' | 'vehicle'
  targetId: string
  tempZone: string
  min: number
  max: number
  points: TempPointVo[]
  abnormalCount: number
  abnormal: boolean
  createdAt?: string
  /** history = 数据库历史记录（非实时传感器数据） */
  dataSource?: string
}

export const tempRecordApi = {
  list: (params?: Record<string, unknown>) =>
    http.get<PageData<TempRecordVo>>('/temp-records', params),
  detail: (id: string) => http.get<TempRecordVo>(`/temp-records/${id}`)
}

export { http }
