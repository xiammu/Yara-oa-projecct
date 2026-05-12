<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="keyword" placeholder="搜索账号/姓名/手机号" clearable class="search-input" @keyup.enter="loadList" />
          <el-select v-model="tenantFilter" clearable placeholder="租户筛选" class="tenant-filter" @change="loadList">
            <el-option v-for="item in tenantOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
          <el-button @click="loadList">查询</el-button>
        </div>
        <div class="toolbar-right">
          <el-button v-if="hasPerm('user:create')" @click="openInvite">手机号邀请</el-button>
          <el-button v-if="hasPerm('user:create')" type="primary" @click="openCreate">新增用户</el-button>
        </div>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" border>
      <el-table-column v-if="canViewField('user', 'tenantId')" label="所属租户" min-width="180">
        <template #default="{ row }">
          <span :class="{ 'dirty-cell': row.tenantDirty }">{{ row.tenantName }}</span>
        </template>
      </el-table-column>
      <el-table-column v-if="canViewField('user', 'deptId')" prop="deptName" label="部门/机构" min-width="150" />
      <el-table-column v-if="canViewField('user', 'username')" prop="username" label="账号" min-width="120" />
      <el-table-column v-if="canViewField('user', 'realName')" prop="realName" label="姓名" min-width="120" />
      <el-table-column v-if="canViewField('user', 'mobile')" prop="mobile" label="手机号" min-width="140" />
      <el-table-column label="数据状态" width="120">
        <template #default="{ row }">
          <el-tag v-if="row.archived" type="info">已归档</el-tag>
          <el-tag v-else-if="row.tenantDirty || row.dirtyMobile" type="danger">脏数据</el-tag>
          <el-tag v-else type="success">正常</el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="canViewField('user', 'roleIds')" label="角色" min-width="180">
        <template #default="{ row }">
          <el-tag v-for="item in row.roleNames" :key="item" class="role-tag">{{ item }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column v-if="canViewField('user', 'enabled')" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button v-if="hasPerm('user:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="hasPerm('user:status')" link type="warning" @click="toggleStatus(row)">{{ row.enabled ? '停用' : '启用' }}</el-button>
          <el-button v-if="hasPerm('user:reset-password')" link type="warning" @click="resetPassword(row)">重置密码</el-button>
          <el-button v-if="hasPerm('user:delete')" link type="danger" @click="remove(row)">归档</el-button>
        </template>
      </el-table-column>
    </el-table>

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

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑用户' : '新增用户'" width="640px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="16">
          <el-col v-if="canViewField('user', 'tenantId')" :span="12">
            <el-form-item label="所属租户" prop="tenantId">
              <el-select v-model="form.tenantId" :disabled="tenantSelectDisabled" @change="tenantChanged">
                <el-option v-for="item in tenantOptions" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" :disabled="!item.enabled" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="canViewField('user', 'deptId')" :span="12">
            <el-form-item label="部门/机构" prop="deptId">
              <el-tree-select
                v-model="form.deptId"
                :data="deptOptions"
                node-key="id"
                check-strictly
                clearable
                :disabled="!canEditField('user', 'deptId')"
                :props="{ label: 'name', children: 'children', value: 'id' }"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col v-if="canViewField('user', 'username')" :span="12">
            <el-form-item label="登录账号" prop="username">
              <el-input v-model="form.username" :disabled="!canEditField('user', 'username')" />
            </el-form-item>
          </el-col>
          <el-col v-if="canViewField('user', 'realName')" :span="12">
            <el-form-item label="姓名" prop="realName">
              <el-input v-model="form.realName" :disabled="!canEditField('user', 'realName')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col v-if="canViewField('user', 'mobile')" :span="12">
            <el-form-item label="手机号" prop="mobile">
              <el-input v-model="form.mobile" :disabled="!canEditField('user', 'mobile')" />
            </el-form-item>
          </el-col>
          <el-col v-if="canViewField('user', 'email')" :span="12">
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" :disabled="!canEditField('user', 'email')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col v-if="canViewField('user', 'password')" :span="12">
            <el-form-item :label="form.id ? '重设密码' : '初始密码'" prop="password">
              <el-input v-model="form.password" :disabled="!canEditField('user', 'password')" placeholder="留空则默认 123456" />
            </el-form-item>
          </el-col>
          <el-col v-if="canViewField('user', 'enabled')" :span="12">
            <el-form-item label="账号状态">
              <el-switch v-model="form.enabled" :disabled="!canEditField('user', 'enabled')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="canViewField('user', 'roleIds')" label="角色分配" prop="roleIds">
          <el-select v-model="form.roleIds" multiple :disabled="!canEditField('user', 'roleIds')" placeholder="请选择角色">
            <el-option v-for="item in roleOptions" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" :disabled="!item.enabled" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="inviteDialogVisible" title="手机号邀请成员" width="620px">
      <el-form ref="inviteFormRef" :model="inviteForm" :rules="inviteRules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="所属租户" prop="tenantId">
              <el-select v-model="inviteForm.tenantId" :disabled="inviteTenantSelectDisabled" @change="inviteTenantChanged">
                <el-option v-for="item in tenantOptions" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" :disabled="!item.enabled" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="部门/机构" prop="deptId">
              <el-tree-select
                v-model="inviteForm.deptId"
                :data="deptOptions"
                node-key="id"
                check-strictly
                clearable
                :props="{ label: 'name', children: 'children', value: 'id' }"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="手机号" prop="mobile">
              <el-input v-model="inviteForm.mobile" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名">
              <el-input v-model="inviteForm.realName" placeholder="可选，登录后可再完善" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="有效天数" prop="expireDays">
              <el-input-number v-model="inviteForm.expireDays" :min="1" :max="30" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="角色分配" prop="roleIds">
          <el-select v-model="inviteForm.roleIds" multiple placeholder="请选择角色">
            <el-option v-for="item in roleOptions" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" :disabled="!item.enabled" />
          </el-select>
        </el-form-item>
        <el-form-item label="邀请备注">
          <el-input v-model="inviteForm.remark" type="textarea" :rows="3" placeholder="可填写企业、岗位或使用说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="inviteDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitInvite">发送邀请</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import type { FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { canEditField, canViewField, hasPerm, isPlatformAdmin } from '@/utils/auth'
import { validateElForm } from '@/utils/form'

const loading = ref(false)
const dialogVisible = ref(false)
const inviteDialogVisible = ref(false)
const keyword = ref('')
const tenantFilter = ref<number | undefined>()
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)
const list = ref<any[]>([])
const tenantOptions = ref<any[]>([])
const roleOptions = ref<any[]>([])
const deptOptions = ref<any[]>([])
const defaultRoleIds = ref<number[]>([])
const formRef = ref()
const inviteFormRef = ref()
const platformAdmin = isPlatformAdmin()
const allowCrossTenantSelect = platformAdmin
const form = reactive({
  id: null as number | null,
  tenantId: Number(localStorage.getItem('tenantId') || '0'),
  deptId: undefined as number | undefined,
  username: '',
  realName: '',
  mobile: '',
  email: '',
  password: '',
  enabled: true,
  roleIds: [] as number[]
})
const inviteForm = reactive({
  tenantId: Number(localStorage.getItem('tenantId') || '0'),
  deptId: undefined as number | undefined,
  mobile: '',
  realName: '',
  roleIds: [] as number[],
  expireDays: 7,
  remark: ''
})

const tenantSelectDisabled = computed(() => !canEditField('user', 'tenantId') || !allowCrossTenantSelect)
const inviteTenantSelectDisabled = computed(() => !allowCrossTenantSelect)

const mobilePattern = /^1\d{10}$/
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const rules = reactive<FormRules>({
  tenantId: [{ required: true, message: '请选择所属租户', trigger: 'change' }],
  deptId: [{ required: true, message: '请选择部门或租户直属机构', trigger: 'change' }],
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  mobile: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error('请输入手机号'))
          return
        }
        if (!mobilePattern.test(String(value).trim())) {
          callback(new Error('请输入正确的 11 位手机号'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  email: [
    {
      validator: (_rule, value, callback) => {
        if (!value || !String(value).trim()) {
          callback()
          return
        }
        if (!emailPattern.test(String(value).trim())) {
          callback(new Error('请输入正确的邮箱地址'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  password: [
    {
      validator: (_rule, value, callback) => {
        if (form.id || !canViewField('user', 'password')) {
          callback()
          return
        }
        if (!value || !String(value).trim()) {
          callback(new Error('请输入初始密码'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  roleIds: [{ required: true, message: '请选择角色分配', trigger: 'change', type: 'array' }]
})

const inviteRules = reactive<FormRules>({
  tenantId: [{ required: true, message: '请选择所属租户', trigger: 'change' }],
  deptId: [{ required: true, message: '请选择部门或租户直属机构', trigger: 'change' }],
  mobile: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error('请输入手机号'))
          return
        }
        if (!mobilePattern.test(String(value).trim())) {
          callback(new Error('请输入正确的 11 位手机号'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  expireDays: [{ required: true, message: '请设置邀请有效天数', trigger: 'change' }],
  roleIds: [{ required: true, message: '请选择角色分配', trigger: 'change', type: 'array' }]
})

const resetForm = () => {
  form.id = null
  form.tenantId = Number(localStorage.getItem('tenantId') || '0')
  form.deptId = undefined
  form.username = ''
  form.realName = ''
  form.mobile = ''
  form.email = ''
  form.password = ''
  form.enabled = true
  form.roleIds = []
}

const resetInviteForm = () => {
  inviteForm.tenantId = Number(localStorage.getItem('tenantId') || '0')
  inviteForm.deptId = undefined
  inviteForm.mobile = ''
  inviteForm.realName = ''
  inviteForm.roleIds = []
  inviteForm.expireDays = 7
  inviteForm.remark = ''
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/system/users', {
      params: { page: page.value, pageSize: pageSize.value, keyword: keyword.value || undefined, tenantId: tenantFilter.value }
    })
    list.value = res?.data?.data?.list || []
    total.value = res?.data?.data?.total || 0
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.msg || error?.message || '用户列表加载失败')
  } finally {
    loading.value = false
  }
}

const normalizeDeptTree = (nodes: any[]) => nodes.map(node => ({
  id: node.id,
  name: node.name,
  children: normalizeDeptTree(node.children || [])
}))

const buildDeptOptions = (tenantId: number, tenants: any[], depts: any[]) => {
  const tenantName = tenants.find((item: any) => Number(item?.id) === Number(tenantId))?.name || '当前租户'
  return [{
    id: 0,
    name: `${tenantName}（直属）`,
    children: normalizeDeptTree(depts || [])
  }]
}

const loadLookup = async (tenantId: number) => {
  try {
    const res = await request.get('/api/system/lookup', {
      headers: {
        'X-Tenant-Id': String(tenantId)
      }
    })
    const data = res?.data?.data || {}
    tenantOptions.value = data.tenants || []
    roleOptions.value = data.roles || []
    deptOptions.value = buildDeptOptions(tenantId, tenantOptions.value, data.depts || [])
    defaultRoleIds.value = Array.isArray(data.defaultRoleIds) ? data.defaultRoleIds : []
  } catch (error: any) {
    tenantOptions.value = []
    roleOptions.value = []
    deptOptions.value = []
    defaultRoleIds.value = []
    ElMessage.error(error?.response?.data?.msg || error?.message || '加载用户基础数据失败')
  }
}

const resolveDefaultTenantId = () => {
  const current = Number(localStorage.getItem('tenantId') || '0')
  return tenantOptions.value.some(item => Number(item.id) === current) ? current : tenantOptions.value.find(item => item.enabled)?.id || current
}

const openCreate = async () => {
  resetForm()
  await loadLookup(form.tenantId)
  form.tenantId = resolveDefaultTenantId()
  if (!form.roleIds.length && defaultRoleIds.value.length) {
    form.roleIds = [...defaultRoleIds.value]
  }
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

const openInvite = async () => {
  resetInviteForm()
  await loadLookup(inviteForm.tenantId)
  inviteForm.tenantId = resolveDefaultTenantId()
  if (!inviteForm.roleIds.length && defaultRoleIds.value.length) {
    inviteForm.roleIds = [...defaultRoleIds.value]
  }
  inviteDialogVisible.value = true
  await nextTick()
  inviteFormRef.value?.clearValidate()
}

const openEdit = async (row: any) => {
  resetForm()
  form.id = row.id
  form.tenantId = row.tenantId
  await loadLookup(form.tenantId)
  form.deptId = row.deptId === 0 ? 0 : (row.deptId || undefined)
  form.username = row.username
  form.realName = row.realName
  form.mobile = row.mobile
  form.email = row.email
  form.password = ''
  form.enabled = row.enabled
  form.roleIds = row.roleIds || []
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
}

const tenantChanged = async (value: number) => {
  form.deptId = 0
  form.roleIds = []
  await loadLookup(value)
  if (defaultRoleIds.value.length) {
    form.roleIds = [...defaultRoleIds.value]
  }
}

const inviteTenantChanged = async (value: number) => {
  inviteForm.deptId = 0
  inviteForm.roleIds = []
  await loadLookup(value)
  if (defaultRoleIds.value.length) {
    inviteForm.roleIds = [...defaultRoleIds.value]
  }
}

watch(tenantOptions, () => {
  if (!tenantFilter.value && tenantOptions.value.length) {
    tenantFilter.value = resolveDefaultTenantId()
  }
})

const submit = async () => {
  const valid = await validateElForm(formRef.value, '请完善用户信息后再保存')
  if (!valid) {
    return
  }
  const payload = {
    tenantId: form.tenantId,
    deptId: form.deptId && form.deptId > 0 ? form.deptId : null,
    username: form.username.trim(),
    realName: form.realName.trim(),
    mobile: form.mobile.trim(),
    email: form.email?.trim() || undefined,
    password: form.password?.trim() || undefined,
    enabled: form.enabled,
    roleIds: form.roleIds
  }
  const res = form.id
    ? await request.put(`/api/system/users/${form.id}`, payload, { headers: { 'X-Tenant-Id': String(form.tenantId) } })
    : await request.post('/api/system/users', payload, { headers: { 'X-Tenant-Id': String(form.tenantId) } })
  if (res.data.code === 200) {
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadList()
    return
  }
  ElMessage.error(res.data.msg || '保存失败')
}

const submitInvite = async () => {
  const valid = await validateElForm(inviteFormRef.value, '请完善邀请信息后再发送')
  if (!valid) {
    return
  }
  const payload = {
    tenantId: inviteForm.tenantId,
    deptId: inviteForm.deptId && inviteForm.deptId > 0 ? inviteForm.deptId : null,
    mobile: inviteForm.mobile.trim(),
    realName: inviteForm.realName?.trim() || undefined,
    roleIds: inviteForm.roleIds,
    expireDays: inviteForm.expireDays,
    remark: inviteForm.remark?.trim() || undefined
  }
  const res = await request.post('/api/auth/invites', payload, {
    headers: { 'X-Tenant-Id': String(inviteForm.tenantId) }
  })
  if (res.data.code === 200) {
    const data = res?.data?.data || {}
    if (data.directJoined) {
      ElMessage.success('该手机号已存在于当前企业，角色已直接分配')
    } else {
      ElMessage.success(`邀请已发送，邀请码：${data.inviteCode}`)
    }
    inviteDialogVisible.value = false
    return
  }
  ElMessage.error(res.data.msg || '邀请失败')
}

const toggleStatus = async (row: any) => {
  const res = await request.put(`/api/system/users/${row.id}/status`, { enabled: !row.enabled })
  if (res.data.code === 200) {
    ElMessage.success('状态已更新')
    loadList()
    return
  }
  ElMessage.error(res.data.msg || '操作失败')
}

const resetPassword = async (row: any) => {
  const res = await request.put(`/api/system/users/${row.id}/reset-password`)
  if (res.data.code === 200) {
    ElMessage.success(`密码已重置为 ${res.data.data.defaultPassword}`)
    return
  }
  ElMessage.error(res.data.msg || '重置失败')
}

const remove = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确认将用户“${row.realName}”归档吗？归档后仅保留历史记录。`, '归档提示', { type: 'warning' })
    const res = await request.delete(`/api/system/users/${row.id}`)
    if (res.data.code === 200) {
      ElMessage.success('已归档')
      loadList()
      return
    }
    ElMessage.error(res.data.msg || '归档失败')
  } catch {
    // noop
  }
}

onMounted(async () => {
  await Promise.all([loadList(), loadLookup(form.tenantId)])
})
</script>

<style scoped>
.toolbar,
.toolbar-left,
.pager {
  display: flex;
  align-items: center;
}
.toolbar {
  justify-content: space-between;
}
.toolbar-left {
  gap: 12px;
}
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.search-input {
  width: 240px;
}
.tenant-filter {
  width: 220px;
}
.dirty-cell {
  color: #d03050;
  font-weight: 600;
}
.pager {
  justify-content: flex-end;
  margin-top: 16px;
}
.role-tag {
  margin-right: 6px;
  margin-bottom: 6px;
}
</style>
