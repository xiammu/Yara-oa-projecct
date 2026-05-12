<template>
  <el-container class="layout-shell">
    <el-aside width="240px">
      <div class="logo">{{ systemName }}</div>
      <el-menu
        router
        :default-active="activeMenuPath"
        :default-openeds="defaultOpeneds"
      >
        <AppMenuNode
          v-for="item in sidebarMenus"
          :key="item.key"
          :node="item"
        />
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="header-left">
          <span class="tenant-label">当前租户</span>
          <el-select
            v-model="tenantId"
            class="tenant-select"
            placeholder="请选择租户"
            :disabled="!canSwitchTenant"
            @change="handleTenantChange"
          >
            <el-option
              v-for="item in tenantOptions"
              :key="item.id"
              :label="item.name || `租户 ${item.id}`"
              :value="String(item.id)"
              :disabled="!item.enabled"
            />
          </el-select>
          <span class="tenant-current-name">{{ currentTenantLabelText }}</span>
          <el-tag v-if="tenantViewActive" type="warning" effect="light">
            正在查看：{{ tenantViewTargetName || currentTenantName || '目标租户' }}
          </el-tag>
          <el-button v-if="tenantViewActive" link type="primary" @click="returnToOriginTenant">返回平台租户</el-button>
        </div>
        <div class="header-right">
          <el-tag size="small" type="info">{{ accessLevelLabel }}</el-tag>
          <el-dropdown @command="handleCommand">
            <span class="account-trigger">
              {{ accountLabel }}
              <el-icon class="account-icon"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="closeOthers" :disabled="openedTabs.length <= 1">关闭其他标签</el-dropdown-item>
                <el-dropdown-item command="closeAll" :disabled="openedTabs.length <= 1">关闭全部标签</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <div class="tabs-wrapper">
        <el-tabs
          :model-value="activeTabPath"
          type="card"
          class="app-tabs"
          @tab-change="handleTabChange"
          @tab-remove="handleTabRemove"
        >
          <el-tab-pane
            v-for="tab in openedTabs"
            :key="tab.path"
            :label="tab.title"
            :name="tab.path"
            :closable="tab.closable"
          />
        </el-tabs>
      </div>
      <UpgradePrompt />
      <el-main>
        <router-view v-slot="{ Component, route: currentRoute }">
          <keep-alive :max="20">
            <component :is="Component" :key="currentRoute.fullPath" />
          </keep-alive>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import type { RouteLocationNormalizedLoaded } from 'vue-router'
import { ArrowDown } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import router from '@/router'
import request from '@/utils/request'
import AppMenuNode, { type SidebarMenuNode } from '@/components/AppMenuNode.vue'
import UpgradePrompt from '@/components/UpgradePrompt.vue'
import { currentTenantLabel, setTenantContext, tenantNameById } from '@/utils/auth'

type OpenTabItem = {
  path: string
  title: string
  closable: boolean
}

const route = useRoute()
const systemName = ref(localStorage.getItem('systemName') || 'Yara ERP')
const tenantId = ref(localStorage.getItem('tenantId') || '')
const tenantOptions = ref<Array<{ id: number; name: string; enabled: boolean }>>([])
const allowedMenuPaths = ref<string[]>(loadMenuPaths())
const accessLevel = ref(localStorage.getItem('accessLevel') || 'TENANT_USER')
const sidebarMenus = ref<SidebarMenuNode[]>([])
const menuTitleMap = ref<Record<string, string>>({})
const openedTabs = ref<OpenTabItem[]>([])
const tenantViewOriginId = ref(localStorage.getItem('tenantViewOriginId') || '')
const tenantViewTargetName = ref(localStorage.getItem('tenantViewTargetName') || '')

const accountLabel = computed(() => {
  const realName = localStorage.getItem('realName')
  const username = localStorage.getItem('username')
  return realName && username ? `${realName}（${username}）` : username || '未登录'
})

const tenantViewActive = computed(() => Boolean(tenantViewOriginId.value))

const currentTenantName = computed(() => {
  const current = tenantOptions.value.find(item => String(item.id) === tenantId.value)
  return current?.name || ''
})

const currentTenantLabelText = computed(() => {
  const tenantName = currentTenantName.value || tenantNameById(tenantId.value)
  if (tenantName && tenantId.value && tenantName !== tenantId.value) {
    return `${tenantName}（ID:${tenantId.value}）`
  }
  return tenantName || tenantId.value || currentTenantLabel()
})

const activeTabPath = computed(() => route.fullPath)

const activeMenuPath = computed(() => normalizeMenuPath(route.path))

const defaultOpeneds = computed(() =>
  sidebarMenus.value.filter(item => item.children.length > 0).map(item => item.key)
)

const accessLevelLabel = computed(() => {
  return {
    PLATFORM_ADMIN: '平台管理员',
    TENANT_ADMIN: '租户管理员',
    TENANT_USER: '租户用户'
  }[accessLevel.value] || '租户用户'
})

const canSwitchTenant = computed(() => tenantOptions.value.length > 1)

function loadMenuPaths() {
  try {
    return JSON.parse(localStorage.getItem('menuPaths') || '[]')
  } catch {
    return []
  }
}

function normalizeMenuPath(path: string) {
  if (path.startsWith('/system/projects/')) {
    return '/system/projects'
  }
  if (path.startsWith('/system/forms/')) {
    return '/system/forms'
  }
  if (path.startsWith('/system/workflow/')) {
    return '/system/workflow'
  }
  if (path.startsWith('/system/approvals/config/')) {
    return '/system/approvals/config'
  }
  if (path.startsWith('/system/approvals/instances/')) {
    return '/system/approvals'
  }
  if (path.startsWith('/system/approvals/')) {
    return '/system/approvals'
  }
  return path
}

const canAccess = (path: string) => {
  if (allowedMenuPaths.value.length === 0) {
    return true
  }
  return allowedMenuPaths.value.some(item => path === item || path.startsWith(`${item}/`))
}

const firstAvailableRoute = () => allowedMenuPaths.value[0] || '/system/dashboard'

const buildSidebarMenus = (nodes: any[]): SidebarMenuNode[] => {
  return (nodes || [])
    .filter(item => Number(item?.type || 1) === 1)
    .map((item) => {
      const path = typeof item?.path === 'string' ? item.path : ''
      const children = buildSidebarMenus(item?.children || [])
      return {
        key: path || `menu-${item.id}`,
        name: item?.name || '',
        path,
        children
      }
    })
    .filter(item => item.children.length > 0 || (item.path && canAccess(item.path)))
}

function rebuildMenuTitleMap(nodes: SidebarMenuNode[], collector: Record<string, string>) {
  nodes.forEach(node => {
    if (node.path) {
      collector[node.path] = node.name
    }
    if (node.children.length) {
      rebuildMenuTitleMap(node.children, collector)
    }
  })
}

function resolveTabTitle(targetRoute: RouteLocationNormalizedLoaded) {
  const menuPath = normalizeMenuPath(targetRoute.path)
  const routeTitle = typeof targetRoute.meta?.title === 'string' ? targetRoute.meta.title : ''
  return menuTitleMap.value[menuPath] || routeTitle || targetRoute.name?.toString() || '未命名页面'
}

function ensureTab(targetRoute: RouteLocationNormalizedLoaded) {
  if (!targetRoute.path.startsWith('/system') || targetRoute.path === '/system') {
    return
  }
  const path = targetRoute.fullPath
  const title = resolveTabTitle(targetRoute)
  const closable = targetRoute.meta?.affix !== true
  const existed = openedTabs.value.find(tab => tab.path === path)
  if (existed) {
    existed.title = title
    existed.closable = closable
    return
  }
  openedTabs.value.push({
    path,
    title,
    closable
  })
}

function refreshTabTitles() {
  openedTabs.value = openedTabs.value.map(tab => {
    const resolved = router.resolve(tab.path)
    return {
      ...tab,
      title: resolveTabTitle(resolved),
      closable: resolved.meta?.affix !== true
    }
  })
}

const loadSession = async () => {
  const res = await request.get('/api/system/session')
  const data = res?.data?.data || {}
  systemName.value = String(data.systemName || localStorage.getItem('systemName') || 'Yara ERP')
  localStorage.setItem('systemName', systemName.value)
  tenantOptions.value = Array.isArray(data.tenants) ? data.tenants.filter(item => item?.enabled !== false) : []
  allowedMenuPaths.value = Array.isArray(data.menuPaths) ? data.menuPaths : []
  localStorage.setItem('permissionKeys', JSON.stringify(Array.isArray(data.permissionKeys) ? data.permissionKeys : []))
  localStorage.setItem('menuPaths', JSON.stringify(allowedMenuPaths.value))
  localStorage.setItem('fieldPermissions', JSON.stringify(data.fieldPermissions && typeof data.fieldPermissions === 'object' ? data.fieldPermissions : {}))
  accessLevel.value = data.accessLevel || 'TENANT_USER'
  localStorage.setItem('accessLevel', accessLevel.value)
  localStorage.setItem('tenantPackage', JSON.stringify(data.tenantPackage || {}))
  localStorage.setItem('securityProfile', JSON.stringify(data.securityProfile || {}))
  const current = tenantOptions.value.find(item => String(item.id) === tenantId.value)
  if (current?.name) {
    setTenantContext({ tenantId: tenantId.value, tenantName: current.name, tenantOptions: tenantOptions.value })
  }
  window.dispatchEvent(new CustomEvent('tenant-package-alert', {
    detail: { message: data?.tenantPackage?.alertMessage || '' }
  }))

  if (!tenantOptions.value.find(item => String(item.id) === tenantId.value)) {
    const firstEnabled = tenantOptions.value.find(item => item.enabled)
    if (firstEnabled) {
      tenantId.value = String(firstEnabled.id)
      localStorage.setItem('tenantId', tenantId.value)
    }
  }

  if (tenantViewOriginId.value && tenantId.value === tenantViewOriginId.value) {
    clearTenantViewState()
  } else if (tenantViewOriginId.value) {
    tenantViewTargetName.value = currentTenantName.value || tenantViewTargetName.value
    localStorage.setItem('tenantViewTargetName', tenantViewTargetName.value)
  }

  if (route.path.startsWith('/system') && route.path !== '/system' && !canAccess(route.path)) {
    await router.replace(firstAvailableRoute())
  }
}

const loadSidebarMenus = async () => {
  const res = await request.get('/api/system/menus/sidebar')
  if (res?.data?.code !== 200) {
    ElMessage.error(res?.data?.msg || '加载菜单失败')
    return
  }
  const nextMenus = buildSidebarMenus(res?.data?.data?.list || [])
  sidebarMenus.value = nextMenus
  const titleMap: Record<string, string> = {}
  rebuildMenuTitleMap(nextMenus, titleMap)
  menuTitleMap.value = titleMap
  refreshTabTitles()
}

const handleTenantChange = (value: string) => {
  const selected = tenantOptions.value.find(item => String(item.id) === String(value))
  if (!selected || selected.enabled === false) {
    const fallbackTenantId = localStorage.getItem('tenantId') || ''
    tenantId.value = fallbackTenantId
    ElMessage.error('无权限访问该租户')
    return
  }
  localStorage.setItem('tenantId', value)
  const selectedName = selected.name || ''
  if (selectedName) {
    localStorage.setItem('tenantName', selectedName)
  }
  if (tenantViewOriginId.value && value === tenantViewOriginId.value) {
    clearTenantViewState()
  } else if (tenantViewOriginId.value) {
    tenantViewTargetName.value = selected.name || ''
    localStorage.setItem('tenantViewTargetName', tenantViewTargetName.value)
  }
  ElMessage.success('租户已切换')
  window.location.reload()
}

const clearTenantViewState = () => {
  tenantViewOriginId.value = ''
  tenantViewTargetName.value = ''
  localStorage.removeItem('tenantViewOriginId')
  localStorage.removeItem('tenantViewTargetName')
}

const returnToOriginTenant = () => {
  if (!tenantViewOriginId.value) {
    return
  }
  localStorage.setItem('tenantId', tenantViewOriginId.value)
  const originName = tenantOptions.value.find(item => String(item.id) === tenantViewOriginId.value)?.name || ''
  if (originName) {
    localStorage.setItem('tenantName', originName)
  }
  clearTenantViewState()
  ElMessage.success('已返回平台租户')
  window.location.reload()
}

const closeOtherTabs = async () => {
  const current = openedTabs.value.find(tab => tab.path === activeTabPath.value)
  openedTabs.value = openedTabs.value.filter(tab => !tab.closable || tab.path === current?.path)
}

const closeAllTabs = async () => {
  const affixTabs = openedTabs.value.filter(tab => !tab.closable)
  openedTabs.value = affixTabs
  const target = affixTabs[0]?.path || firstAvailableRoute()
  if (target !== route.fullPath) {
    await router.push(target)
  }
}

const handleCommand = async (command: string) => {
  if (command === 'closeOthers') {
    await closeOtherTabs()
    return
  }
  if (command === 'closeAll') {
    await closeAllTabs()
    return
  }
  if (command !== 'logout') {
    return
  }

  try {
    await ElMessageBox.confirm('确认退出当前登录账号吗？', '退出登录', {
      type: 'warning',
      confirmButtonText: '退出',
      cancelButtonText: '取消'
    })

    await request.post('/api/logout').catch(() => undefined)
    localStorage.removeItem('token')
    localStorage.removeItem('userId')
    localStorage.removeItem('username')
    localStorage.removeItem('realName')
    localStorage.removeItem('tenantId')
    localStorage.removeItem('menuPaths')
    localStorage.removeItem('permissionKeys')
    localStorage.removeItem('fieldPermissions')
    localStorage.removeItem('accessLevel')
    localStorage.removeItem('tenantPackage')
    localStorage.removeItem('securityProfile')
    clearTenantViewState()
    await router.push('/login')
  } catch {
    // 取消退出时保持当前页面状态
  }
}

const handleTabChange = async (targetPath: string | number) => {
  const path = String(targetPath || '')
  if (!path || path === route.fullPath) {
    return
  }
  await router.push(path)
}

const handleTabRemove = async (targetPath: string | number) => {
  const path = String(targetPath || '')
  const currentIndex = openedTabs.value.findIndex(tab => tab.path === path)
  if (currentIndex < 0) {
    return
  }
  const targetTab = openedTabs.value[currentIndex]
  if (!targetTab.closable) {
    return
  }
  openedTabs.value.splice(currentIndex, 1)
  if (route.fullPath !== path) {
    return
  }
  const fallback = openedTabs.value[currentIndex] || openedTabs.value[currentIndex - 1]
  await router.push(fallback?.path || firstAvailableRoute())
}

function handleSystemNameChanged(event: Event) {
  const nextName = (event as CustomEvent<{ systemName?: string }>).detail?.systemName
  if (!nextName) {
    return
  }
  systemName.value = nextName
  localStorage.setItem('systemName', nextName)
}

watch(
  () => route.fullPath,
  () => {
    ensureTab(route)
  },
  { immediate: true }
)

onMounted(() => {
  window.addEventListener('app-menu-changed', loadSidebarMenus)
  window.addEventListener('app-system-name-changed', handleSystemNameChanged)
  void (async () => {
    await loadSession()
    await loadSidebarMenus()
    ensureTab(route)
  })()
})

onUnmounted(() => {
  window.removeEventListener('app-menu-changed', loadSidebarMenus)
  window.removeEventListener('app-system-name-changed', handleSystemNameChanged)
})
</script>

<style scoped>
.layout-shell {
  height: 100vh;
}

.el-aside {
  border-right: 1px solid #eee;
  background: #fff;
}

.logo {
  min-height: 60px;
  display: flex;
  align-items: center;
  padding: 0 20px;
  font-weight: bold;
  line-height: 1.4;
  border-bottom: 1px solid #eee;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #eee;
  background: #fff;
  padding: 0 20px;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.tenant-label {
  color: #606266;
  font-size: 14px;
}

.tenant-select {
  width: 180px;
}

.tenant-current-name {
  color: #606266;
  font-size: 13px;
}

.account-trigger {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #303133;
  cursor: pointer;
}

.account-icon {
  font-size: 12px;
}

.tabs-wrapper {
  padding: 0 12px;
  background: #fff;
  border-bottom: 1px solid #ebeef5;
}

.app-tabs {
  margin-bottom: -1px;
}

.app-tabs :deep(.el-tabs__header) {
  margin: 0;
}

.app-tabs :deep(.el-tabs__nav-wrap) {
  padding-top: 10px;
}

.app-tabs :deep(.el-tabs__item) {
  height: 34px;
  line-height: 34px;
}

.el-main {
  background: #f5f7fa;
}
</style>
