import { createRouter, createWebHistory } from 'vue-router'

function normalizeRoutePath(path: string) {
  const routeMap: Record<string, string> = {
    '/dashboard': '/system/dashboard',
    '/project': '/system/projects',
    '/system/user': '/system/users',
    '/forms': '/system/forms',
    '/workflow': '/system/workflow',
    '/approvals': '/system/approvals'
  }
  return routeMap[path] || path
}

const routes = [
  // 兼容侧边栏直接路径
  { path: '/dashboard', redirect: '/system/dashboard' },
  { path: '/project', redirect: '/system/projects' },
  { path: '/system/user', redirect: '/system/users' },
  { path: '/forms', redirect: '/system/forms' },
  { path: '/workflow', redirect: '/system/workflow' },
  { path: '/approvals', redirect: '/system/approvals' },
  // 登录页路由（100%匹配文件位置）
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue')
  },
  // 后台布局路由
  {
    path: '/system',
    component: () => import('@/views/Layout.vue'),
    redirect: '/system/dashboard',
    children: [
      // 首页
      {
        path: 'dashboard',
        name: 'Dashboard',
        meta: { title: '工作台', affix: true },
        component: () => import('@/views/dashboard/index.vue')
      },
      // 用户管理页
      {
        path: 'tenants',
        name: 'TenantList',
        meta: { title: '租户管理' },
        component: () => import('@/views/system/TenantList.vue')
      },
      {
        path: 'menus',
        name: 'MenuList',
        meta: { title: '菜单管理' },
        component: () => import('@/views/system/MenuList.vue')
      },
      {
        path: 'packages',
        name: 'PackageList',
        meta: { title: '套餐管理' },
        component: () => import('@/views/system/PackageList.vue')
      },
      {
        path: 'platform-config',
        name: 'PlatformConfig',
        meta: { title: '参数配置' },
        component: () => import('@/views/system/PlatformConfig.vue')
      },
      {
        path: 'depts',
        name: 'DeptList',
        meta: { title: '部门管理' },
        component: () => import('@/views/system/DeptList.vue')
      },
      {
        path: 'roles',
        name: 'RoleList',
        meta: { title: '角色管理' },
        component: () => import('@/views/system/RoleList.vue')
      },
      {
        path: 'users',
        name: 'UserList',
        meta: { title: '用户管理' },
        component: () => import('@/views/system/UserList.vue')
      },
      {
        path: '',
        redirect: '/system/dashboard'
      },
      // 项目管理页
      {
        path: 'projects',
        name: 'ProjectList',
        meta: { title: '项目管理' },
        component: () => import('@/views/project/index.vue')
      },
      {
        path: 'projects/:id',
        name: 'ProjectDetail',
        meta: { title: '项目详情' },
        component: () => import('@/views/project/detail.vue')
      },
      {
        path: 'forms',
        name: 'FormList',
        meta: { title: '表单引擎' },
        component: () => import('@/views/form/index.vue')
      },
      {
        path: 'forms/new',
        name: 'FormCreate',
        meta: { title: '新建表单' },
        component: () => import('@/views/form/editor.vue')
      },
      {
        path: 'forms/:id/edit',
        name: 'FormEdit',
        meta: { title: '编辑表单' },
        component: () => import('@/views/form/editor.vue')
      },
      {
        path: 'workflow',
        name: 'WorkflowDesigner',
        meta: { title: '流程引擎' },
        component: () => import('@/views/workflow/index.vue')
      },
      {
        path: 'workflow/new',
        name: 'WorkflowCreate',
        meta: { title: '新建流程' },
        component: () => import('@/views/workflow/index.vue')
      },
      {
        path: 'workflow/:id/edit',
        name: 'WorkflowEdit',
        meta: { title: '编辑流程' },
        component: () => import('@/views/workflow/index.vue')
      },
      {
        path: 'approvals',
        name: 'WorkflowApprovals',
        meta: { title: '审批中心' },
        component: () => import('@/views/workflow/approvals.vue')
      },
      {
        path: 'approvals/config',
        name: 'WorkflowApprovalConfig',
        meta: { title: '审批中心配置' },
        component: () => import('@/views/workflow/approval-config.vue')
      },
      {
        path: 'approvals/config/new',
        name: 'WorkflowApprovalConfigCreate',
        meta: { title: '新建审批模板' },
        component: () => import('@/views/workflow/approval-config-editor.vue')
      },
      {
        path: 'approvals/config/:id/edit',
        name: 'WorkflowApprovalConfigEdit',
        meta: { title: '编辑审批模板' },
        component: () => import('@/views/workflow/approval-config-editor.vue')
      },
      {
        path: 'approvals/instances/:id',
        name: 'WorkflowApprovalDetail',
        meta: { title: '审批详情' },
        component: () => import('@/views/workflow/detail.vue')
      },
      // 系统设置页
      {
        path: 'setting',
        name: 'SystemSetting',
        meta: { title: '系统设置' },
        component: () => import('@/views/system/setting/index.vue')
      },
      {
        path: 'setting/security',
        name: 'SystemSettingSecurity',
        meta: { title: '安全治理' },
        component: () => import('@/views/system/setting/security.vue')
      },
      {
        path: 'setting/audit',
        name: 'SystemSettingAudit',
        meta: { title: '操作审计' },
        component: () => import('@/views/system/setting/audit.vue')
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：强制未登录跳登录页，逻辑100%正确
router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('token')
  const menuPaths = (() => {
    try {
      return JSON.parse(localStorage.getItem('menuPaths') || '[]')
    } catch {
      return []
    }
  })()
  // 访问登录页，直接放行
  if (to.path === '/login') {
    next()
    return
  }
  // 有token，放行；无token，强制跳登录页
  if (!token) {
    next('/login')
    return
  }

  if (Array.isArray(menuPaths) && menuPaths.length > 0 && to.path.startsWith('/system') && to.path !== '/system') {
    const normalizedCurrent = normalizeRoutePath(to.path)
    const normalizedMenuPaths = menuPaths.map(menuPath => normalizeRoutePath(menuPath))
    const matched = normalizedMenuPaths.some(menuPath => normalizedCurrent === menuPath || normalizedCurrent.startsWith(`${menuPath}/`))
    if (!matched) {
      next(normalizeRoutePath(menuPaths[0] || '/system/dashboard'))
      return
    }
  }
  next()
})

export default router
