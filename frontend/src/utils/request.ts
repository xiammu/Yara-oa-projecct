import axios from 'axios'
import { ElMessage } from 'element-plus'

const PACKAGE_ALERT_KEYWORDS = ['升级', '套餐', '续费', '到期', '未开通']
const AUTH_STORAGE_KEYS = [
  'token',
  'userId',
  'mobileOwnerUserId',
  'username',
  'realName',
  'tenantId',
  'tenantOptions',
  'menuPaths',
  'permissionKeys',
  'fieldPermissions',
  'accessLevel',
  'tenantPackage',
  'securityProfile',
  'tenantViewOriginId',
  'tenantViewTargetName'
]

function emitPackageAlert(message?: string) {
  if (typeof window === 'undefined' || !message) {
    return
  }
  if (!PACKAGE_ALERT_KEYWORDS.some(keyword => message.includes(keyword))) {
    return
  }
  window.dispatchEvent(new CustomEvent('tenant-package-alert', {
    detail: { message }
  }))
}

function clearAuthState() {
  AUTH_STORAGE_KEYS.forEach(key => localStorage.removeItem(key))
}

function handleUnauthorized(message?: string) {
  clearAuthState()
  if (typeof window !== 'undefined' && window.location.pathname !== '/login') {
    ElMessage.error(message || '登录已失效，请重新登录')
    window.location.href = '/login'
  }
}

const request = axios.create({
  timeout: 15000
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  const tenantId = localStorage.getItem('tenantId') || ''
  config.headers = config.headers ?? {}
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  if (tenantId && !String(config.url || '').startsWith('/api/system/public-config')) {
    config.headers['X-Tenant-Id'] = config.headers['X-Tenant-Id'] || tenantId
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const message = response?.data?.msg
    const code = response?.data?.code
    if (code === 401) {
      handleUnauthorized(message)
      return Promise.reject(new Error(message || '登录已失效'))
    }
    if (response?.data?.code !== 200) {
      emitPackageAlert(message)
    }
    return response
  },
  (error) => {
    const status = error?.response?.status
    const message = error?.response?.data?.msg || error?.message || '请求失败'
    if (status === 401) {
      handleUnauthorized(message)
      return Promise.reject(error)
    }
    emitPackageAlert(message)
    ElMessage.error(message)
    return Promise.reject(error)
  }
)

export default request
