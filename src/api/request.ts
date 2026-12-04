/**
 * 统一请求封装
 * - 统一 Token 注入与刷新
 * - 统一错误处理与业务码校验
 * - 统一加载状态（可通过 onLoading 注册全局指示器）
 */

export interface ApiResult<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

export interface PageData<T> {
  records: T[]
  total: number
  page: number
  size: number
}

const TOKEN_KEY = 'yl-logistics-token'
const USER_KEY = 'yl-logistics-user'

/** 开发环境走 Vite 代理；生产环境可通过 VITE_API_BASE 指定完整地址 */
const BASE_URL = (import.meta.env.VITE_API_BASE as string) || '/api/v1'

let loadingCount = 0
const loadingListeners: Array<(loading: boolean) => void> = []

export function onLoadingChange(fn: (loading: boolean) => void) {
  loadingListeners.push(fn)
}

function emitLoading() {
  const loading = loadingCount > 0
  loadingListeners.forEach((fn) => fn(loading))
}

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) || ''
}

export function setToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function getCachedUser<T>(): T | null {
  const raw = localStorage.getItem(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as T
  } catch {
    return null
  }
}

export function setCachedUser(user: unknown) {
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

export class ApiError extends Error {
  code: number
  constructor(code: number, message: string) {
    super(message)
    this.code = code
    this.name = 'ApiError'
  }
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  query?: Record<string, unknown>
  body?: unknown
  /** 不弹出全局错误提示（由调用方自行处理） */
  silent?: boolean
  /** 401 时不自动跳转登录（如登录接口自身） */
  skipAuthRedirect?: boolean
}

function buildUrl(path: string, query?: Record<string, unknown>) {
  if (!query) return `${BASE_URL}${path}`
  const params = new URLSearchParams()
  Object.entries(query).forEach(([k, v]) => {
    if (v === undefined || v === null || v === '') return
    params.append(k, String(v))
  })
  const qs = params.toString()
  return qs ? `${BASE_URL}${path}?${qs}` : `${BASE_URL}${path}`
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = 'GET', query, body, silent = false, skipAuthRedirect = false } = options
  const headers: Record<string, string> = { 'Content-Type': 'application/json; charset=utf-8' }
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  loadingCount++
  emitLoading()
  let res: Response
  try {
    res = await fetch(buildUrl(path, query), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body)
    })
  } catch (e) {
    loadingCount--
    emitLoading()
    const err = new ApiError(0, `无法连接后端服务（${BASE_URL}），请确认服务已启动或网络可用`)
    if (!silent) notifyError(err.message)
    throw err
  }
  loadingCount--
  emitLoading()

  if (res.status === 401) {
    if (!skipAuthRedirect) {
      clearToken()
      if (!location.hash.startsWith('#/login')) {
        location.hash = '#/login'
      }
    }
    const msg = '登录已过期，请重新登录'
    if (!silent) notifyError(msg)
    throw new ApiError(401, msg)
  }

  let payload: ApiResult<T> | null = null
  try {
    payload = (await res.json()) as ApiResult<T>
  } catch {
    payload = null
  }

  if (!res.ok || !payload) {
    const msg = payload?.message || `请求失败（HTTP ${res.status}）`
    if (!silent) notifyError(msg)
    throw new ApiError(payload?.code || res.status, msg)
  }

  if (payload.code !== 200) {
    if (!silent) notifyError(payload.message)
    throw new ApiError(payload.code, payload.message)
  }

  return payload.data
}

/** 轻量错误提示：避免额外依赖，沿用 Element Plus 全局消息 */
function notifyError(message: string) {
  const w = window as unknown as { ElMessage?: (opts: Record<string, unknown>) => void }
  if (w.ElMessage) {
    w.ElMessage({ message, type: 'error', duration: 3000 })
    return
  }
  console.warn('[API]', message)
}

export const http = {
  get: <T>(path: string, query?: Record<string, unknown>, opts?: RequestOptions) =>
    request<T>(path, { ...opts, method: 'GET', query }),
  post: <T>(path: string, body?: unknown, opts?: RequestOptions) =>
    request<T>(path, { ...opts, method: 'POST', body }),
  put: <T>(path: string, body?: unknown, opts?: RequestOptions) =>
    request<T>(path, { ...opts, method: 'PUT', body }),
  del: <T>(path: string, query?: Record<string, unknown>, opts?: RequestOptions) =>
    request<T>(path, { ...opts, method: 'DELETE', query })
}
