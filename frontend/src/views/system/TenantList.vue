<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="keyword" placeholder="搜索租户名称/编码" clearable class="search-input" @keyup.enter="loadList" />
          <el-button @click="loadList">查询</el-button>
          <div class="status-switch">
            <span>显示停用/删除租户</span>
            <el-switch v-model="showInactiveTenants" @change="handleShowInactiveChange" />
          </div>
        </div>
        <el-button v-if="hasPerm('tenant:create')" type="primary" @click="openCreate">新增租户</el-button>
      </div>
    </template>

    <div class="tenant-list-summary">
      <el-tag type="success">启用租户 {{ listSummary.enabledCount }}</el-tag>
      <el-tag v-if="showInactiveTenants" type="info">停用租户 {{ listSummary.disabledCount }}</el-tag>
      <el-tag v-if="showInactiveTenants && listSummary.deletedCount > 0" type="danger">删除租户 {{ listSummary.deletedCount }}</el-tag>
      <span class="tenant-list-summary__tip">
        {{ showInactiveTenants ? '已按“启用优先、停用后置”排序展示。' : '当前仅展示启用状态的租户。' }}
      </span>
    </div>

    <section class="tenant-section">
      <div class="tenant-section__header">
        <div>
          <strong>启用租户</strong>
          <p>默认优先展示可正常登录和可配置的租户。</p>
        </div>
        <el-tag type="success">{{ enabledTenants.length }}</el-tag>
      </div>
      <el-table
        v-loading="loading"
        :data="enabledTenants"
        border
        :row-class-name="tenantRowClassName"
        empty-text="当前页暂无启用租户"
      >
        <el-table-column label="租户名称" min-width="220">
          <template #default="{ row }">
            <span>{{ row.name }} (企业号:{{ row.id }})</span>
          </template>
        </el-table-column>
        <el-table-column prop="code" label="租户编码" min-width="120" />
        <el-table-column label="套餐" min-width="180">
          <template #default="{ row }">
            <div class="package-cell">
              <strong>{{ row.packageName }}</strong>
              <span>{{ row.packageCode }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="订阅状态" min-width="180">
          <template #default="{ row }">
            <div class="package-cell">
              <el-tag :type="row.packageStatus === 'EXPIRED' ? 'danger' : 'success'">{{ row.packageStatus || 'ACTIVE' }}</el-tag>
              <span>{{ row.expireTime || '未设置到期时间' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="功能上限" min-width="260">
          <template #default="{ row }">
            <div class="limit-cell">
              <span>用户 {{ row.maxUserCount }}</span>
              <span>角色 {{ row.maxRoleCount }}</span>
              <span>表单 {{ row.maxFormCount }}</span>
              <span>流程 {{ row.maxProcessCount }}</span>
              <span>项目 {{ row.maxProjectCount }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="contactName" label="联系人" min-width="100" />
        <el-table-column prop="contactMobile" label="联系电话" min-width="130" />
        <el-table-column label="安全策略" min-width="220">
          <template #default="{ row }">
            <div class="security-tags">
              <el-tag size="small" :type="row.approvalCenterEnabled ? 'success' : 'info'">审批中心{{ row.approvalCenterEnabled ? '开' : '关' }}</el-tag>
              <el-tag size="small" :type="row.projectEnabled ? 'success' : 'info'">项目{{ row.projectEnabled ? '开' : '关' }}</el-tag>
              <el-tag size="small" :type="row.operationAuditEnabled ? 'success' : 'warning'">审计{{ row.operationAuditEnabled ? '开' : '关' }}</el-tag>
              <el-tag size="small" :type="row.threeMemberSeparationEnabled ? 'success' : 'warning'">三员分立</el-tag>
              <el-tag size="small" :type="row.privilegeGuardEnabled ? 'success' : 'warning'">越权防护</el-tag>
              <el-tag size="small">{{ row.cryptoMode === 'GM' ? '国密模式' : '标准模式' }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="菜单功能配置" min-width="160">
          <template #default="{ row }">
            <el-tag :type="row.menuPermissionConfigured ? 'success' : 'info'">
              {{ row.menuPermissionConfigured ? '已自定义' : '默认全量开放' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button link type="success" :disabled="!row.enabled" @click="enterTenant(row)">登录租户</el-button>
            <el-button v-if="hasPerm('tenant:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="hasPerm('tenant:status')" link type="warning" @click="toggleStatus(row)">{{ row.enabled ? '停用' : '启用' }}</el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <el-collapse v-if="showInactiveTenants" v-model="collapsedGroups" class="tenant-collapse">
      <el-collapse-item name="inactive">
        <template #title>
          <div class="tenant-section__header tenant-section__header--collapse">
            <div>
              <strong>停用/删除租户</strong>
              <p>默认折叠收起，当前系统暂以停用租户归组展示。</p>
            </div>
            <el-tag type="info">{{ listSummary.disabledCount + listSummary.deletedCount }}</el-tag>
          </div>
        </template>
        <el-table
          :data="disabledTenants"
          border
          :row-class-name="tenantRowClassName"
          empty-text="当前页暂无停用租户"
        >
        <el-table-column label="租户名称" min-width="220">
          <template #default="{ row }">
            <span class="tenant-name-muted">{{ row.name }} (企业号:{{ row.id }})</span>
          </template>
        </el-table-column>
          <el-table-column prop="code" label="租户编码" min-width="120">
            <template #default="{ row }">
              <span class="tenant-name-muted">{{ row.code }}</span>
            </template>
          </el-table-column>
          <el-table-column label="套餐" min-width="180">
            <template #default="{ row }">
              <div class="package-cell">
                <strong class="tenant-name-muted">{{ row.packageName }}</strong>
                <span>{{ row.packageCode }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="订阅状态" min-width="180">
            <template #default="{ row }">
              <div class="package-cell">
                <el-tag type="info">{{ row.packageStatus || 'INACTIVE' }}</el-tag>
                <span>{{ row.expireTime || '未设置到期时间' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="功能上限" min-width="260">
            <template #default="{ row }">
              <div class="limit-cell">
                <span>用户 {{ row.maxUserCount }}</span>
                <span>角色 {{ row.maxRoleCount }}</span>
                <span>表单 {{ row.maxFormCount }}</span>
                <span>流程 {{ row.maxProcessCount }}</span>
                <span>项目 {{ row.maxProjectCount }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="contactName" label="联系人" min-width="100" />
          <el-table-column prop="contactMobile" label="联系电话" min-width="130" />
          <el-table-column label="菜单功能配置" min-width="160">
            <template #default="{ row }">
              <el-tag :type="row.menuPermissionConfigured ? 'success' : 'info'">
                {{ row.menuPermissionConfigured ? '已自定义' : '默认全量开放' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-tag type="info">{{ row.enabled ? '启用' : '已停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="280" fixed="right">
            <template #default="{ row }">
              <el-button link type="success" :disabled="!row.enabled" @click="enterTenant(row)">登录租户</el-button>
              <el-button v-if="hasPerm('tenant:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button v-if="hasPerm('tenant:status')" link type="warning" @click="toggleStatus(row)">{{ row.enabled ? '停用' : '启用' }}</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-collapse-item>
    </el-collapse>

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        background
        layout="total, prev, pager, next"
        :total="total"
        @current-change="loadList"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑租户' : '新增租户'" width="980px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="租户名称" prop="name">
              <el-input v-model="form.name" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="租户编码" prop="code">
              <el-input v-model="form.code" placeholder="仅支持字母、数字、中划线、下划线" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="联系人">
              <el-input v-model="form.contactName" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话">
              <el-input v-model="form.contactMobile" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">套餐控制</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="套餐模板" prop="packageId">
              <el-select v-model="form.packageId" class="full-width" placeholder="请选择套餐" @change="handlePackageChange">
                <el-option
                  v-for="item in packageCatalog"
                  :key="item.id"
                  :label="`${item.name}（${item.code}）/ ID:${item.id}`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="订阅状态">
              <el-select v-model="form.packageStatus" class="full-width">
                <el-option label="生效中" value="ACTIVE" />
                <el-option label="试用中" value="TRIAL_ACTIVE" />
                <el-option label="已过期" value="EXPIRED" />
                <el-option label="已停用" value="INACTIVE" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="套餐编码">
              <el-input v-model="form.packageCode" readonly />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="套餐名称">
              <el-input v-model="form.packageName" readonly />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="到期时间">
              <el-date-picker
                v-model="form.expireTime"
                type="datetime"
                class="full-width"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="请选择到期时间"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="用户上限">
              <el-input-number v-model="form.maxUserCount" :min="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="角色上限">
              <el-input-number v-model="form.maxRoleCount" :min="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="表单上限">
              <el-input-number v-model="form.maxFormCount" :min="1" class="full-width" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="流程上限">
              <el-input-number v-model="form.maxProcessCount" :min="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="项目上限">
              <el-input-number v-model="form.maxProjectCount" :min="1" class="full-width" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">安全与功能</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="审批中心">
              <el-switch v-model="form.approvalCenterEnabled" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="项目管理">
              <el-switch v-model="form.projectEnabled" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="操作审计">
              <el-switch v-model="form.operationAuditEnabled" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="三员分立">
              <el-switch v-model="form.threeMemberSeparationEnabled" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="越权防护">
              <el-switch v-model="form.privilegeGuardEnabled" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="国密模式">
              <el-radio-group v-model="form.cryptoMode">
                <el-radio-button value="STANDARD">标准</el-radio-button>
                <el-radio-button value="GM">国密</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" />
        </el-form-item>

        <el-divider content-position="left">菜单与功能权限配置</el-divider>
        <div class="menu-config-head">
          <div>
            <strong>租户菜单树</strong>
            <p>左侧菜单、页面入口和按钮权限都会受这里的租户级开关控制。</p>
          </div>
          <div class="menu-config-status">
            <el-tag :type="menuConfigured ? 'success' : 'info'">
              {{ menuConfigured ? '已启用租户级自定义' : '默认全量开放' }}
            </el-tag>
            <el-tag v-if="menuSaveStatus" :type="menuSaveStatusType">{{ menuSaveStatus }}</el-tag>
          </div>
        </div>
        <el-alert
          :closable="false"
          type="info"
          show-icon
          title="编辑已有租户时，勾选变化会自动同步到后端；新建租户会在首次保存时写入菜单功能配置。"
        />
        <el-skeleton v-if="menuMetaLoading" :rows="6" animated />
        <el-form-item v-else label-width="0" class="menu-tree-form-item">
          <el-tree
            ref="menuTreeRef"
            class="permission-tree"
            node-key="id"
            show-checkbox
            default-expand-all
            :data="platformMenuTree"
            :props="{ label: 'name', children: 'children' }"
            @check="handleMenuCheck"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { hasPerm } from '@/utils/auth'
import { validateElForm } from '@/utils/form'

const router = useRouter()
const loading = ref(false)
const dialogVisible = ref(false)
const submitLoading = ref(false)
const keyword = ref('')
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const list = ref<any[]>([])
const showInactiveTenants = ref(false)
const collapsedGroups = ref<string[]>([])
const packageCatalog = ref<any[]>([])
const platformMenuTree = ref<any[]>([])
const defaultCheckedMenuIds = ref<number[]>([])
const menuMetaLoading = ref(false)
const menuConfigured = ref(false)
const menuSaveStatus = ref('')
const menuSaveStatusType = ref<'success' | 'info' | 'warning'>('info')
const listSummary = ref({
  enabledCount: 0,
  disabledCount: 0,
  deletedCount: 0
})
const formRef = ref()
const menuTreeRef = ref()
let menuAutoSaveTimer: ReturnType<typeof setTimeout> | null = null
let suspendMenuAutoSave = false

const enabledTenants = computed(() => list.value.filter(item => item.enabled))
const disabledTenants = computed(() => list.value.filter(item => !item.enabled))

const form = reactive({
  id: null as number | null,
  name: '',
  code: '',
  contactName: '',
  contactMobile: '',
  packageId: null as number | null,
  packageCode: 'BASIC',
  packageName: '基础版',
  packageStatus: 'ACTIVE',
  maxUserCount: 200,
  maxRoleCount: 20,
  maxFormCount: 50,
  maxProcessCount: 50,
  maxProjectCount: 100,
  approvalCenterEnabled: true,
  projectEnabled: true,
  operationAuditEnabled: true,
  threeMemberSeparationEnabled: true,
  privilegeGuardEnabled: true,
  cryptoMode: 'STANDARD',
  expireTime: '',
  enabled: true
})

const codePattern = /^[A-Za-z0-9_-]{2,64}$/
const mobilePattern = /^1\d{10}$/

const rules = reactive({
  name: [
    { required: true, message: '请输入租户名称', trigger: 'blur' }
  ],
  code: [
    { required: true, message: '请输入租户编码', trigger: 'blur' },
    {
      validator: (_rule: any, value: string, callback: (error?: Error) => void) => {
        if (!value || !value.trim()) {
          callback(new Error('请输入租户编码'))
          return
        }
        if (!codePattern.test(value.trim())) {
          callback(new Error('租户编码仅支持字母数字中划线下划线'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  contactMobile: [
    {
      validator: (_rule: any, value: string, callback: (error?: Error) => void) => {
        if (!value || !value.trim()) {
          callback()
          return
        }
        if (!mobilePattern.test(value.trim())) {
          callback(new Error('联系电话需为 11 位手机号'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  packageId: [
    { required: true, message: '请选择套餐模板', trigger: 'change' }
  ]
})

const formatDateTime = (date: Date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  const second = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}:${second}`
}

const calcExpireTime = (days = 365) => {
  const date = new Date()
  date.setDate(date.getDate() + (days > 0 ? days : 365))
  return formatDateTime(date)
}

const flattenMenuIds = (nodes: any[] = []) =>
  nodes.flatMap(node => [node.id, ...(node.children?.length ? flattenMenuIds(node.children) : [])])

const collectSelectedMenuIds = () => {
  const checked = menuTreeRef.value?.getCheckedKeys?.() || []
  const halfChecked = menuTreeRef.value?.getHalfCheckedKeys?.() || []
  return Array.from(new Set([...(checked as number[]), ...(halfChecked as number[])]))
}

const setMenuTreeChecked = async (menuIds: number[]) => {
  await nextTick()
  suspendMenuAutoSave = true
  menuTreeRef.value?.setCheckedKeys(menuIds)
  await nextTick()
  suspendMenuAutoSave = false
}

const loadTenantMenuMeta = async () => {
  if (platformMenuTree.value.length > 0) {
    return
  }
  menuMetaLoading.value = true
  try {
    const res = await request.get('/api/system/tenants/menu-tree')
    platformMenuTree.value = res?.data?.data?.list || []
    defaultCheckedMenuIds.value = res?.data?.data?.defaultCheckedMenuIds || flattenMenuIds(platformMenuTree.value)
  } finally {
    menuMetaLoading.value = false
  }
}

const loadTenantMenuConfig = async (tenantId: number) => {
  menuMetaLoading.value = true
  try {
    const res = await request.get(`/api/system/tenants/${tenantId}/menu-permissions`)
    const data = res?.data?.data || {}
    menuConfigured.value = data.configured === true
    menuSaveStatus.value = menuConfigured.value ? '已加载当前租户配置' : '当前为默认全量开放'
    menuSaveStatusType.value = 'info'
    await setMenuTreeChecked(Array.isArray(data.menuIds) ? data.menuIds : defaultCheckedMenuIds.value)
  } finally {
    menuMetaLoading.value = false
  }
}

const persistTenantMenuConfig = async (silent = false) => {
  if (!form.id) {
    return
  }
  const menuIds = collectSelectedMenuIds()
  try {
    const res = await request.put(`/api/system/tenants/${form.id}/menu-permissions`, { menuIds })
    if (res?.data?.code === 200) {
      menuConfigured.value = true
      menuSaveStatus.value = '菜单与功能权限已实时保存'
      menuSaveStatusType.value = 'success'
      if (!silent) {
        ElMessage.success('菜单与功能权限已保存')
      }
      await loadList()
      return
    }
    menuSaveStatus.value = res?.data?.msg || '菜单配置保存失败'
    menuSaveStatusType.value = 'warning'
    if (!silent) {
      ElMessage.error(menuSaveStatus.value)
    }
  } catch {
    menuSaveStatus.value = '菜单配置保存失败'
    menuSaveStatusType.value = 'warning'
  }
}

const handleMenuCheck = () => {
  if (!form.id || suspendMenuAutoSave) {
    return
  }
  if (menuAutoSaveTimer) {
    clearTimeout(menuAutoSaveTimer)
  }
  menuSaveStatus.value = '菜单勾选已变更，正在同步...'
  menuSaveStatusType.value = 'info'
  menuAutoSaveTimer = setTimeout(() => {
    persistTenantMenuConfig(true)
  }, 400)
}

const applyPackage = (pkg?: any) => {
  if (!pkg) {
    return
  }
  form.packageId = pkg.id
  form.packageCode = pkg.code || ''
  form.packageName = pkg.name || ''
  form.maxUserCount = Number(pkg.maxUserCount || form.maxUserCount)
  form.maxRoleCount = Number(pkg.maxRoleCount || form.maxRoleCount)
  form.maxFormCount = Number(pkg.maxFormCount || form.maxFormCount)
  form.maxProcessCount = Number(pkg.maxProcessCount || form.maxProcessCount)
  form.maxProjectCount = Number(pkg.maxProjectCount || form.maxProjectCount)
  form.approvalCenterEnabled = pkg.approvalCenterEnabled !== false
  form.projectEnabled = pkg.projectEnabled !== false
  form.operationAuditEnabled = pkg.operationAuditEnabled !== false
  form.threeMemberSeparationEnabled = pkg.threeMemberSeparationEnabled !== false
  form.privilegeGuardEnabled = pkg.privilegeGuardEnabled !== false
  form.cryptoMode = pkg.cryptoMode || 'STANDARD'
  form.packageStatus = pkg.trialPackage ? 'TRIAL_ACTIVE' : 'ACTIVE'
  if (!form.expireTime) {
    form.expireTime = calcExpireTime(Number(pkg.durationDays || 365))
  }
}

const resetForm = () => {
  form.id = null
  form.name = ''
  form.code = ''
  form.contactName = ''
  form.contactMobile = ''
  form.packageId = null
  form.packageCode = 'BASIC'
  form.packageName = '基础版'
  form.packageStatus = 'ACTIVE'
  form.maxUserCount = 200
  form.maxRoleCount = 20
  form.maxFormCount = 50
  form.maxProcessCount = 50
  form.maxProjectCount = 100
  form.approvalCenterEnabled = true
  form.projectEnabled = true
  form.operationAuditEnabled = true
  form.threeMemberSeparationEnabled = true
  form.privilegeGuardEnabled = true
  form.cryptoMode = 'STANDARD'
  form.expireTime = ''
  form.enabled = true
  menuConfigured.value = false
  menuSaveStatus.value = '新租户将默认开放全部菜单功能，可按需收敛'
  menuSaveStatusType.value = 'info'
  applyPackage(packageCatalog.value[0])
}

const loadPackageCatalog = async () => {
  const res = await request.get('/api/system/packages')
  packageCatalog.value = res?.data?.data?.list || []
  if (!form.packageId && packageCatalog.value.length > 0) {
    applyPackage(packageCatalog.value[0])
  }
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/system/tenants', {
      params: {
        page: page.value,
        pageSize: pageSize.value,
        keyword: keyword.value || undefined,
        status: showInactiveTenants.value ? 'ALL' : 'ENABLED'
      }
    })
    list.value = res?.data?.data?.list || []
    total.value = res?.data?.data?.total || 0
    listSummary.value = {
      enabledCount: Number(res?.data?.data?.summary?.enabledCount || 0),
      disabledCount: Number(res?.data?.data?.summary?.disabledCount || 0),
      deletedCount: Number(res?.data?.data?.summary?.deletedCount || 0)
    }
  } finally {
    loading.value = false
  }
}

const handleShowInactiveChange = async () => {
  page.value = 1
  collapsedGroups.value = []
  await loadList()
}

const handlePackageChange = (packageId: number) => {
  applyPackage(packageCatalog.value.find(item => item.id === packageId))
}

const openCreate = async () => {
  resetForm()
  await loadTenantMenuMeta()
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
  await setMenuTreeChecked(defaultCheckedMenuIds.value)
}

const openEdit = async (row: any) => {
  resetForm()
  form.id = row.id
  form.name = row.name
  form.code = row.code
  form.contactName = row.contactName
  form.contactMobile = row.contactMobile
  form.packageId = row.currentPackageId || null
  form.packageCode = row.packageCode || 'BASIC'
  form.packageName = row.packageName || '基础版'
  form.packageStatus = row.packageStatus || 'ACTIVE'
  form.maxUserCount = Number(row.maxUserCount || 200)
  form.maxRoleCount = Number(row.maxRoleCount || 20)
  form.maxFormCount = Number(row.maxFormCount || 50)
  form.maxProcessCount = Number(row.maxProcessCount || 50)
  form.maxProjectCount = Number(row.maxProjectCount || 100)
  form.approvalCenterEnabled = row.approvalCenterEnabled !== false
  form.projectEnabled = row.projectEnabled !== false
  form.operationAuditEnabled = row.operationAuditEnabled !== false
  form.threeMemberSeparationEnabled = row.threeMemberSeparationEnabled !== false
  form.privilegeGuardEnabled = row.privilegeGuardEnabled !== false
  form.cryptoMode = row.cryptoMode || 'STANDARD'
  form.expireTime = row.expireTime || ''
  form.enabled = row.enabled
  menuConfigured.value = row.menuPermissionConfigured === true
  await loadTenantMenuMeta()
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
  await loadTenantMenuConfig(row.id)
}

const submit = async () => {
  const valid = await validateElForm(formRef.value, '请完善租户信息后再保存')
  if (!valid) {
    return
  }
  const menuIds = collectSelectedMenuIds()
  if (!menuIds.length) {
    ElMessage.error('请至少保留一个菜单或功能权限')
    return
  }
  const payload = {
    name: form.name.trim(),
    code: form.code.trim(),
    contactName: form.contactName?.trim() || undefined,
    contactMobile: form.contactMobile?.trim() || undefined,
    packageId: form.packageId,
    packageCode: form.packageCode,
    packageName: form.packageName,
    packageStatus: form.packageStatus,
    maxUserCount: form.maxUserCount,
    maxRoleCount: form.maxRoleCount,
    maxFormCount: form.maxFormCount,
    maxProcessCount: form.maxProcessCount,
    maxProjectCount: form.maxProjectCount,
    approvalCenterEnabled: form.approvalCenterEnabled,
    projectEnabled: form.projectEnabled,
    operationAuditEnabled: form.operationAuditEnabled,
    threeMemberSeparationEnabled: form.threeMemberSeparationEnabled,
    privilegeGuardEnabled: form.privilegeGuardEnabled,
    cryptoMode: form.cryptoMode,
    expireTime: form.expireTime || undefined,
    enabled: form.enabled,
    menuIds
  }
  submitLoading.value = true
  try {
    const res = form.id
      ? await request.put(`/api/system/tenants/${form.id}`, payload)
      : await request.post('/api/system/tenants', payload)
    if (res.data.code === 200) {
      ElMessage.success('保存成功')
      dialogVisible.value = false
      await loadList()
      return
    }
    ElMessage.error(res.data.msg || '保存失败')
  } catch {
    // Error toast is handled globally by the request interceptor.
  } finally {
    submitLoading.value = false
  }
}

const toggleStatus = async (row: any) => {
  const res = await request.put(`/api/system/tenants/${row.id}/status`, { enabled: !row.enabled })
  if (res.data.code === 200) {
    ElMessage.success('状态已更新')
    await loadList()
    return
  }
  ElMessage.error(res.data.msg || '操作失败')
}

const tenantRowClassName = ({ row }: { row: any }) => (row.enabled ? '' : 'tenant-row-disabled')

const enterTenant = async (row: any) => {
  if (!row?.id) {
    ElMessage.error('租户信息无效')
    return
  }
  const res = await request.post(`/api/system/tenants/${row.id}/login`)
  if (res?.data?.code !== 200) {
    ElMessage.error(res?.data?.msg || '进入租户失败')
    return
  }
  const currentTenantId = localStorage.getItem('tenantId') || ''
  if (currentTenantId !== String(row.id) && !localStorage.getItem('tenantViewOriginId')) {
    localStorage.setItem('tenantViewOriginId', currentTenantId)
  }
  localStorage.setItem('tenantId', String(row.id))
  localStorage.setItem('tenantViewTargetName', row.name || '')
  ElMessage.success(`已进入租户：${row.name || row.code || row.id}`)
  await router.push('/system/dashboard')
  window.location.reload()
}

onMounted(async () => {
  await Promise.all([loadPackageCatalog(), loadList(), loadTenantMenuMeta()])
})
</script>

<style scoped>
.toolbar,
.toolbar-left,
.pager,
.menu-config-head,
.menu-config-status {
  display: flex;
  align-items: center;
}

.toolbar,
.menu-config-head {
  justify-content: space-between;
}

.toolbar-left,
.menu-config-status {
  gap: 12px;
}

.status-switch,
.tenant-list-summary,
.tenant-section__header {
  display: flex;
  align-items: center;
}

.status-switch,
.tenant-list-summary {
  gap: 10px;
}

.status-switch {
  margin-left: 8px;
  color: #606266;
  font-size: 13px;
}

.search-input {
  width: 240px;
}

.pager {
  justify-content: flex-end;
  margin-top: 16px;
}

.tenant-list-summary {
  margin-bottom: 16px;
}

.tenant-list-summary__tip {
  color: #909399;
  font-size: 13px;
}

.tenant-section {
  margin-bottom: 16px;
}

.tenant-section__header {
  justify-content: space-between;
  margin-bottom: 12px;
}

.tenant-section__header p {
  margin: 6px 0 0;
  color: #909399;
  font-size: 12px;
}

.tenant-section__header--collapse {
  width: 100%;
  padding-right: 12px;
}

.tenant-collapse {
  margin-bottom: 16px;
}

.package-cell,
.limit-cell,
.security-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 10px;
}

.package-cell {
  flex-direction: column;
  gap: 2px;
}

.package-cell span {
  color: #909399;
  font-size: 12px;
}

.full-width {
  width: 100%;
}

.menu-config-head {
  margin-bottom: 12px;
}

.menu-config-head p {
  margin: 6px 0 0;
  color: #7a8699;
  font-size: 12px;
}

.menu-tree-form-item {
  margin-top: 14px;
  margin-bottom: 0;
}

.permission-tree {
  width: 100%;
  min-height: 360px;
  padding: 16px;
  border: 1px solid #ebeef5;
  border-radius: 12px;
  background: #fbfcff;
}

.tenant-name-muted {
  color: #909399;
}

:deep(.tenant-row-disabled) {
  color: #909399;
}

:deep(.tenant-row-disabled td) {
  background: #fafafa;
}
</style>
