function readPermissionKeys(): string[] {
  try {
    const raw = JSON.parse(localStorage.getItem('permissionKeys') || '[]')
    return Array.isArray(raw) ? raw : []
  } catch {
    return []
  }
}

function readAccessLevel(): string {
  const value = localStorage.getItem('accessLevel') || 'TENANT_USER'
  return typeof value === 'string' && value.trim() ? value.trim() : 'TENANT_USER'
}

type FieldAccess = {
  visible?: boolean
  editable?: boolean
}

type FieldPermissionMap = Record<string, Record<string, FieldAccess>>
type TenantPackageInfo = {
  featureCodes?: string[]
  alertMessage?: string
  [key: string]: any
}

type TenantContext = {
  tenantId?: string | number | null
  tenantName?: string | null
  tenantOptions?: Array<{ id?: number | string; name?: string; enabled?: boolean }>
}

function readFieldPermissions(): FieldPermissionMap {
  try {
    const raw = JSON.parse(localStorage.getItem('fieldPermissions') || '{}')
    return raw && typeof raw === 'object' ? raw : {}
  } catch {
    return {}
  }
}

function readTenantPackage(): TenantPackageInfo {
  try {
    const raw = JSON.parse(localStorage.getItem('tenantPackage') || '{}')
    return raw && typeof raw === 'object' ? raw : {}
  } catch {
    return {}
  }
}

function readTenantOptions(): Array<{ id?: number | string; name?: string; enabled?: boolean }> {
  try {
    const raw = JSON.parse(localStorage.getItem('tenantOptions') || '[]')
    return Array.isArray(raw) ? raw : []
  } catch {
    return []
  }
}

export function tenantNameById(tenantId?: string | number | null): string {
  const normalizedId = String(tenantId || '').trim()
  if (!normalizedId) {
    return ''
  }
  const storedName = String(localStorage.getItem('tenantName') || '').trim()
  if (storedName) {
    return storedName
  }
  const option = readTenantOptions().find(item => String(item?.id || '') === normalizedId)
  return String(option?.name || '').trim()
}

export function currentTenantLabel(): string {
  const tenantId = String(localStorage.getItem('tenantId') || '').trim()
  const tenantName = String(localStorage.getItem('tenantName') || tenantNameById(tenantId) || '').trim()
  if (tenantName && tenantId && tenantName !== tenantId) {
    return `${tenantName}（ID:${tenantId}）`
  }
  return tenantName || tenantId || '未选择租户'
}

export function setTenantContext(context: TenantContext) {
  const tenantId = String(context.tenantId || '').trim()
  const tenantName = String(context.tenantName || '').trim()
  if (tenantId) {
    localStorage.setItem('tenantId', tenantId)
  }
  if (tenantName) {
    localStorage.setItem('tenantName', tenantName)
  }
  if (Array.isArray(context.tenantOptions)) {
    localStorage.setItem('tenantOptions', JSON.stringify(context.tenantOptions))
  }
}

export function hasPerm(permission: string): boolean {
  if (!permission) {
    return true
  }
  return readPermissionKeys().includes(permission)
}

export function hasAnyPerm(permissions: string[]): boolean {
  if (!permissions.length) {
    return true
  }
  const granted = new Set(readPermissionKeys())
  return permissions.some(permission => granted.has(permission))
}

export function currentAccessLevel(): string {
  return readAccessLevel()
}

export function isPlatformAdmin(): boolean {
  return readAccessLevel() === 'PLATFORM_ADMIN'
}

export function isTenantAdmin(): boolean {
  return readAccessLevel() === 'TENANT_ADMIN'
}

export function tenantPackageInfo(): TenantPackageInfo {
  return readTenantPackage()
}

export function hasFeatureCode(featureCode: string): boolean {
  if (!featureCode) {
    return true
  }
  const featureCodes = readTenantPackage().featureCodes
  if (!Array.isArray(featureCodes) || featureCodes.length === 0) {
    return true
  }
  return featureCodes.includes(featureCode)
}

export function fieldAccess(moduleCode: string, fieldKey: string): Required<FieldAccess> {
  const access = readFieldPermissions()?.[moduleCode]?.[fieldKey] || {}
  return {
    visible: access.visible !== false,
    editable: access.editable !== false
  }
}

export function canViewField(moduleCode: string, fieldKey: string): boolean {
  return fieldAccess(moduleCode, fieldKey).visible
}

export function canEditField(moduleCode: string, fieldKey: string): boolean {
  const access = fieldAccess(moduleCode, fieldKey)
  return access.visible && access.editable
}
