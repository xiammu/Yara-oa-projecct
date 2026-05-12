<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <span>角色与权限配置</span>
        <el-button v-if="hasPerm('role:create')" type="primary" @click="openCreate">新增角色</el-button>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" border>
      <el-table-column prop="name" label="角色名称" min-width="140" />
      <el-table-column prop="code" label="角色编码" min-width="140" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.fixed" type="warning">固定角色</el-tag>
          <span v-else>自定义</span>
        </template>
      </el-table-column>
      <el-table-column label="权限层级" min-width="120">
        <template #default="{ row }">
          <el-tag :type="row.accessLevel === 'PLATFORM_ADMIN' ? 'danger' : row.accessLevel === 'TENANT_ADMIN' ? 'warning' : 'info'">
            {{ accessLevelLabel(row.accessLevel) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="数据权限" min-width="170">
        <template #default="{ row }">
          <div class="scope-cell">
            <strong>{{ dataScopeLabel(row.dataScope) }}</strong>
            <span>{{ dataScopeDescription(row.dataScope) }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="菜单权限" min-width="220">
        <template #default="{ row }">
          <el-tag v-for="item in menuNameList(row.menuIds)" :key="item" class="role-tag">{{ item }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="字段权限" min-width="220">
        <template #default="{ row }">
          <div class="field-summary">
            <el-tag v-for="item in roleFieldSummary(row.fieldPermissions)" :key="item" class="role-tag" type="info">{{ item }}</el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button v-if="hasAnyPerm(['role:member:view', 'role:manage'])" link type="primary" @click="openMembers(row)">成员</el-button>
          <el-button v-if="hasPerm('role:update') && !row.fixed" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="hasPerm('role:status') && !row.fixed" link type="warning" @click="toggleStatus(row)">{{ row.enabled ? '停用' : '启用' }}</el-button>
          <el-button v-if="hasPerm('role:delete') && !row.fixed" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑角色' : '新增角色'" width="1080px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="角色名称" prop="name">
              <el-input v-model="form.name" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="角色编码" prop="code">
              <el-input v-model="form.code" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="权限层级" prop="accessLevel">
              <el-select v-model="form.accessLevel" class="full-width">
                <el-option
                  v-for="item in availableAccessLevelOptions"
                  :key="item.code"
                  :label="item.label"
                  :value="item.code"
                >
                  <div class="scope-option">
                    <strong>{{ item.label }}</strong>
                    <span>{{ item.description }}</span>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="数据权限" prop="dataScope">
              <el-select v-model="form.dataScope" class="full-width">
                <el-option
                  v-for="item in dataScopeOptions"
                  :key="item.code"
                  :label="item.label"
                  :value="item.code"
                >
                  <div class="scope-option">
                    <strong>{{ item.label }}</strong>
                    <span>{{ item.description }}</span>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="form.enabled" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="菜单权限" required>
          <el-tree
            ref="menuTreeRef"
            class="permission-tree"
            node-key="id"
            show-checkbox
            default-expand-all
            :data="menuTree"
            :props="{ label: 'name', children: 'children' }"
          />
        </el-form-item>
        <el-form-item v-if="isCustomScope" label="部门范围" required>
          <el-tree
            ref="deptTreeRef"
            class="permission-tree"
            node-key="id"
            show-checkbox
            default-expand-all
            :data="deptTree"
            :props="{ label: 'name', children: 'children' }"
          />
        </el-form-item>

        <el-form-item label="字段权限">
          <div class="field-module-grid">
            <el-card v-for="module in fieldModules" :key="module.moduleCode" shadow="never" class="field-module-card">
              <template #header>
                <div class="field-module-head">
                  <strong>{{ module.moduleName }}</strong>
                  <span>{{ moduleVisibleCount(module) }}/{{ module.fields.length }} 可见</span>
                </div>
              </template>

              <el-table :data="module.fields" size="small" border>
                <el-table-column prop="groupName" label="分组" width="110" />
                <el-table-column prop="fieldLabel" label="字段" min-width="140" />
                <el-table-column label="可见" width="90" align="center">
                  <template #default="{ row }">
                    <el-switch
                      :model-value="fieldPermission(row.moduleCode, row.fieldKey).visible"
                      @change="value => updateFieldPermission(row.moduleCode, row.fieldKey, 'visible', value)"
                    />
                  </template>
                </el-table-column>
                <el-table-column label="可编辑" width="100" align="center">
                  <template #default="{ row }">
                    <el-switch
                      :model-value="fieldPermission(row.moduleCode, row.fieldKey).editable"
                      :disabled="!fieldPermission(row.moduleCode, row.fieldKey).visible"
                      @change="value => updateFieldPermission(row.moduleCode, row.fieldKey, 'editable', value)"
                    />
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="memberDialogVisible" :title="memberDialogTitle" width="980px">
      <el-table v-loading="memberLoading" :data="memberList" border>
        <el-table-column prop="realName" label="姓名" min-width="120">
          <template #default="{ row }">{{ row.realName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="username" label="账号" min-width="140" />
        <el-table-column prop="deptName" label="部门" min-width="140" />
        <el-table-column prop="mobile" label="手机号" min-width="130">
          <template #default="{ row }">{{ row.mobile || '-' }}</template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="180">
          <template #default="{ row }">{{ row.email || '-' }}</template>
        </el-table-column>
        <el-table-column prop="addTime" label="添加时间" min-width="170">
          <template #default="{ row }">{{ row.addTime || '-' }}</template>
        </el-table-column>
        <el-table-column prop="addBy" label="添加人" min-width="120">
          <template #default="{ row }">{{ row.addBy || '-' }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <div class="member-footer">
          <span>共 {{ memberList.length }} 位成员</span>
          <el-button @click="memberDialogVisible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import type { FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasAnyPerm, hasPerm } from '@/utils/auth'
import { validateElForm } from '@/utils/form'

type FieldPermissionRow = {
  moduleCode: string
  fieldKey: string
  visible: boolean
  editable: boolean
}

const loading = ref(false)
const dialogVisible = ref(false)
const memberDialogVisible = ref(false)
const memberLoading = ref(false)
const list = ref<any[]>([])
const memberList = ref<any[]>([])
const menuTree = ref<any[]>([])
const deptTree = ref<any[]>([])
const fieldModules = ref<any[]>([])
const dataScopeOptions = ref<any[]>([])
const accessLevelOptions = ref<any[]>([])
const formRef = ref()
const menuTreeRef = ref()
const deptTreeRef = ref()
const menuNameMap = ref<Record<string, string>>({})
const currentRole = ref<any>(null)
const form = reactive({
  id: null as number | null,
  name: '',
  code: '',
  accessLevel: 'TENANT_USER',
  dataScope: 'TENANT',
  enabled: true,
  menuIds: [] as number[],
  deptIds: [] as number[],
  fieldPermissions: [] as FieldPermissionRow[]
})

const rules = reactive<FormRules>({
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入角色编码', trigger: 'blur' }],
  accessLevel: [{ required: true, message: '请选择权限层级', trigger: 'change' }],
  dataScope: [{ required: true, message: '请选择数据权限', trigger: 'change' }]
})

const isCustomScope = computed(() => form.dataScope === 'CUSTOM')
const availableAccessLevelOptions = computed(() => {
  if (hasPerm('tenant:manage')) {
    return accessLevelOptions.value
  }
  return accessLevelOptions.value.filter((item: any) => item.code !== 'PLATFORM_ADMIN')
})
const memberDialogTitle = computed(() => {
  if (!currentRole.value) {
    return '角色成员'
  }
  return `${currentRole.value.name} · 关联成员`
})

const rebuildMenuNameMap = (nodes: any[], map: Record<string, string>) => {
  nodes.forEach(node => {
    map[String(node.id)] = node.name
    if (node.children?.length) {
      rebuildMenuNameMap(node.children, map)
    }
  })
}

const menuNameList = (ids: number[]) => ids?.map(id => menuNameMap.value[String(id)]).filter(Boolean) || []

const dataScopeLabel = (code: string) => dataScopeOptions.value.find((item: any) => item.code === code)?.label || code
const dataScopeDescription = (code: string) => dataScopeOptions.value.find((item: any) => item.code === code)?.description || ''
const accessLevelLabel = (code: string) => accessLevelOptions.value.find((item: any) => item.code === code)?.label || code

const roleFieldSummary = (permissions: FieldPermissionRow[] = []) => {
  const visibleMap = new Map<string, number>()
  permissions.forEach(item => {
    if (!item.visible) {
      return
    }
    visibleMap.set(item.moduleCode, (visibleMap.get(item.moduleCode) || 0) + 1)
  })
  return fieldModules.value.map((module: any) => `${module.moduleName} ${visibleMap.get(module.moduleCode) || 0}/${module.fields.length}`)
}

const buildFieldPermissionDefaults = () =>
  fieldModules.value.flatMap((module: any) =>
    (module.fields || []).map((field: any) => ({
      moduleCode: module.moduleCode,
      fieldKey: field.fieldKey,
      visible: field.visible !== false,
      editable: field.editable !== false
    }))
  )

const mergeFieldPermissions = (savedPermissions: FieldPermissionRow[] = []) => {
  const savedMap = new Map(savedPermissions.map(item => [`${item.moduleCode}::${item.fieldKey}`, item]))
  return buildFieldPermissionDefaults().map(item => {
    const saved = savedMap.get(`${item.moduleCode}::${item.fieldKey}`)
    const visible = saved?.visible ?? item.visible
    return {
      ...item,
      visible,
      editable: visible ? (saved?.editable ?? item.editable) : false
    }
  })
}

const fieldPermission = (moduleCode: string, fieldKey: string) =>
  form.fieldPermissions.find(item => item.moduleCode === moduleCode && item.fieldKey === fieldKey) || {
    moduleCode,
    fieldKey,
    visible: true,
    editable: true
  }

const updateFieldPermission = (moduleCode: string, fieldKey: string, key: 'visible' | 'editable', value: boolean) => {
  const target = form.fieldPermissions.find(item => item.moduleCode === moduleCode && item.fieldKey === fieldKey)
  if (!target) {
    return
  }
  if (key === 'visible') {
    target.visible = value
    target.editable = value ? target.editable : false
    return
  }
  target.editable = value
}

const moduleVisibleCount = (module: any) =>
  form.fieldPermissions.filter(item => item.moduleCode === module.moduleCode && item.visible).length

const loadMeta = async () => {
  const [menusRes, deptRes, roleRes] = await Promise.all([
    request.get('/api/system/menus/tree'),
    request.get('/api/system/depts/tree'),
    request.get('/api/system/roles')
  ])
  menuTree.value = menusRes?.data?.data?.list || []
  deptTree.value = deptRes?.data?.data?.list || []
  list.value = roleRes?.data?.data?.list || []
  fieldModules.value = (roleRes?.data?.data?.fieldModules || []).map((module: any) => ({
    ...module,
    fields: (module.fields || []).map((field: any) => ({
      ...field,
      moduleCode: module.moduleCode
    }))
  }))
  dataScopeOptions.value = roleRes?.data?.data?.dataScopeOptions || []
  accessLevelOptions.value = roleRes?.data?.data?.accessLevelOptions || []
  const nextMap: Record<string, string> = {}
  rebuildMenuNameMap(menuTree.value, nextMap)
  menuNameMap.value = nextMap
}

const resetForm = () => {
  form.id = null
  form.name = ''
  form.code = ''
  form.accessLevel = availableAccessLevelOptions.value[0]?.code || 'TENANT_USER'
  form.dataScope = dataScopeOptions.value[0]?.code || 'TENANT'
  form.enabled = true
  form.menuIds = []
  form.deptIds = []
  form.fieldPermissions = mergeFieldPermissions()
}

const openCreate = async () => {
  resetForm()
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
  menuTreeRef.value?.setCheckedKeys([])
  deptTreeRef.value?.setCheckedKeys([])
}

const openEdit = async (row: any) => {
  resetForm()
  form.id = row.id
  form.name = row.name
  form.code = row.code
  form.accessLevel = availableAccessLevelOptions.value.some((item: any) => item.code === row.accessLevel)
    ? (row.accessLevel || 'TENANT_USER')
    : (availableAccessLevelOptions.value[0]?.code || 'TENANT_USER')
  form.dataScope = row.dataScope
  form.enabled = row.enabled
  form.menuIds = row.menuIds || []
  form.deptIds = row.deptIds || []
  form.fieldPermissions = mergeFieldPermissions(row.fieldPermissions || [])
  dialogVisible.value = true
  await nextTick()
  formRef.value?.clearValidate()
  menuTreeRef.value?.setCheckedKeys(form.menuIds)
  deptTreeRef.value?.setCheckedKeys(form.deptIds)
}

const openMembers = async (row: any) => {
  currentRole.value = row
  memberDialogVisible.value = true
  memberLoading.value = true
  try {
    const res = await request.get(`/api/system/roles/${row.id}/members`)
    if (res?.data?.code === 200) {
      memberList.value = res?.data?.data?.list || []
      return
    }
    memberList.value = []
    ElMessage.error(res?.data?.msg || '加载角色成员失败')
  } finally {
    memberLoading.value = false
  }
}

const submit = async () => {
  const valid = await validateElForm(formRef.value, '请完善角色信息后再保存')
  if (!valid) {
    return
  }
  const checkedMenuIds = menuTreeRef.value?.getCheckedKeys() || []
  if (!checkedMenuIds.length) {
    ElMessage.error('请至少选择一个菜单权限')
    return
  }
  const checkedDeptIds = isCustomScope.value ? (deptTreeRef.value?.getCheckedKeys() || []) : []
  if (isCustomScope.value && !checkedDeptIds.length) {
    ElMessage.error('自定义数据权限至少要选择一个部门')
    return
  }
  const payload = {
    name: form.name.trim(),
    code: form.code.trim(),
    accessLevel: form.accessLevel,
    dataScope: form.dataScope,
    enabled: form.enabled,
    menuIds: checkedMenuIds,
    deptIds: checkedDeptIds,
    fieldPermissions: form.fieldPermissions.map(item => ({
      moduleCode: item.moduleCode,
      fieldKey: item.fieldKey,
      visible: item.visible,
      editable: item.visible && item.editable
    }))
  }
  const res = form.id
    ? await request.put(`/api/system/roles/${form.id}`, payload)
    : await request.post('/api/system/roles', payload)
  if (res.data.code === 200) {
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await loadMeta()
    return
  }
  ElMessage.error(res.data.msg || '保存失败')
}

const remove = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确认删除角色“${row.name}”吗？`, '删除提示', { type: 'warning' })
    const res = await request.delete(`/api/system/roles/${row.id}`)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      await loadMeta()
      return
    }
    ElMessage.error(res.data.msg || '删除失败')
  } catch {
    // noop
  }
}

const toggleStatus = async (row: any) => {
  const res = await request.put(`/api/system/roles/${row.id}/status`, { enabled: !row.enabled })
  if (res.data.code === 200) {
    ElMessage.success('状态已更新')
    await loadMeta()
    return
  }
  ElMessage.error(res.data.msg || '操作失败')
}

onMounted(async () => {
  loading.value = true
  try {
    await loadMeta()
    resetForm()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.member-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  color: #606266;
}

.full-width {
  width: 100%;
}

.permission-tree {
  width: 100%;
  padding: 12px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
}

.role-tag {
  margin-right: 6px;
  margin-bottom: 6px;
}

.scope-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.scope-cell strong {
  color: #1f2d3d;
}

.scope-cell span,
.scope-option span,
.field-module-head span {
  color: #7a8699;
  font-size: 12px;
}

.scope-option {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.field-summary {
  display: flex;
  flex-wrap: wrap;
}

.field-module-grid {
  display: grid;
  width: 100%;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.field-module-card {
  border-radius: 14px;
}

.field-module-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

@media (max-width: 960px) {
  .field-module-grid {
    grid-template-columns: 1fr;
  }
}
</style>
