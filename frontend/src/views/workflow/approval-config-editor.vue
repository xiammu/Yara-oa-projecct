<template>
  <div class="approval-config-editor">
    <section class="page-hero">
      <div class="hero-copy">
        <p class="hero-kicker">Approval Template Editor</p>
        <h1>{{ isEdit ? '编辑审批模板' : '新增审批模板' }}</h1>
        <p>把基础信息、关联表单、可见与管理权限、字段权限及提交/编辑权限统一收口到二级编辑页，保存后即可在审批中心生效。</p>
      </div>
      <div class="hero-actions">
        <el-button @click="goBack">返回列表</el-button>
        <el-button :loading="loading" @click="loadData">刷新</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存模板</el-button>
      </div>
    </section>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="editor-form">
      <el-card shadow="never">
        <template #header><div class="section-head"><h3>基础信息</h3><p>定义模板名称、编码、描述及启停状态。</p></div></template>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="模板名称" prop="name">
              <el-input v-model="form.name" maxlength="128" placeholder="请输入审批模板名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="模板编码" prop="code">
              <el-input v-model="form.code" maxlength="64" placeholder="如 AP_EXPENSE_CENTER" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="模板描述">
              <el-input v-model="form.description" type="textarea" :rows="3" maxlength="255" show-word-limit placeholder="请输入模板描述" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="模板状态">
              <el-switch v-model="form.enabled" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-card>

      <el-card shadow="never">
        <template #header><div class="section-head"><h3>关联配置</h3><p>先选业务模块，再勾选会出现在审批中心的表单。</p></div></template>
        <el-row :gutter="16">
          <el-col :span="10">
            <el-form-item label="业务模块" prop="moduleCode">
              <el-select v-model="form.moduleCode" class="full-width" placeholder="请选择业务模块" @change="handleModuleChange">
                <el-option v-for="item in lookup.modules" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="14">
            <el-form-item label="关联表单" prop="formIds">
              <el-select v-model="form.formIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择一个或多个表单" @change="syncFieldPermissions">
                <el-option v-for="item in filteredForms" :key="item.id" :label="formOptionLabel(item)" :value="item.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert
          v-if="!availableFormsForCurrentModule.length"
          type="info"
          :closable="false"
          show-icon
          title="当前业务模块下暂无可关联表单，请先在表单引擎开启审批并绑定流程。"
        />
      </el-card>

      <el-card shadow="never">
        <template #header><div class="section-head"><h3>权限配置</h3><p>控制哪些人可以看到模板，哪些人可以进入二级页维护模板。</p></div></template>
        <div class="permission-grid">
          <section class="permission-block">
            <h4>可见员工</h4>
            <div class="scope-picker">
              <div class="scope-picker__item">
                <label>角色</label>
                <el-select v-model="form.visibleScope.roleIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择角色">
                <el-option v-for="item in lookup.roles" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" />
                </el-select>
              </div>
              <div class="scope-picker__item">
                <label>部门</label>
                <el-tree-select v-model="form.visibleScope.deptIds" :data="lookup.depts" multiple show-checkbox check-strictly default-expand-all node-key="id" class="full-width" :props="{ label: 'name', children: 'children' }" placeholder="请选择部门" />
              </div>
              <div class="scope-picker__item">
                <label>人员</label>
                <el-select v-model="form.visibleScope.userIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择人员">
                  <el-option v-for="item in lookup.users" :key="item.id" :label="`${item.displayName || item.name}（ID:${item.id}）`" :value="item.id" />
                </el-select>
              </div>
            </div>
          </section>
          <section class="permission-block">
            <h4>可管理人员</h4>
            <div class="scope-picker">
              <div class="scope-picker__item">
                <label>角色</label>
                <el-select v-model="form.manageScope.roleIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择角色">
                  <el-option v-for="item in lookup.roles" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" />
                </el-select>
              </div>
              <div class="scope-picker__item">
                <label>部门</label>
                <el-tree-select v-model="form.manageScope.deptIds" :data="lookup.depts" multiple show-checkbox check-strictly default-expand-all node-key="id" class="full-width" :props="{ label: 'name', children: 'children' }" placeholder="请选择部门" />
              </div>
              <div class="scope-picker__item">
                <label>人员</label>
                <el-select v-model="form.manageScope.userIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择人员">
                  <el-option v-for="item in lookup.users" :key="item.id" :label="`${item.displayName || item.name}（ID:${item.id}）`" :value="item.id" />
                </el-select>
              </div>
            </div>
          </section>
        </div>
      </el-card>

      <el-card shadow="never">
        <template #header><div class="section-head"><h3>表单管理权限</h3><p>控制字段可见/可编辑，以及谁可以提交或编辑当前模板。</p></div></template>
        <div class="permission-grid">
          <section class="permission-block">
            <h4>提交权限</h4>
            <div class="scope-picker">
              <div class="scope-picker__item">
                <label>角色</label>
                <el-select v-model="form.submitScope.roleIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择角色">
                  <el-option v-for="item in lookup.roles" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" />
                </el-select>
              </div>
              <div class="scope-picker__item">
                <label>部门</label>
                <el-tree-select v-model="form.submitScope.deptIds" :data="lookup.depts" multiple show-checkbox check-strictly default-expand-all node-key="id" class="full-width" :props="{ label: 'name', children: 'children' }" placeholder="请选择部门" />
              </div>
              <div class="scope-picker__item">
                <label>人员</label>
                <el-select v-model="form.submitScope.userIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择人员">
                  <el-option v-for="item in lookup.users" :key="item.id" :label="`${item.displayName || item.name}（ID:${item.id}）`" :value="item.id" />
                </el-select>
              </div>
            </div>
          </section>
          <section class="permission-block">
            <h4>编辑权限</h4>
            <div class="scope-picker">
              <div class="scope-picker__item">
                <label>角色</label>
                <el-select v-model="form.editScope.roleIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择角色">
                  <el-option v-for="item in lookup.roles" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" />
                </el-select>
              </div>
              <div class="scope-picker__item">
                <label>部门</label>
                <el-tree-select v-model="form.editScope.deptIds" :data="lookup.depts" multiple show-checkbox check-strictly default-expand-all node-key="id" class="full-width" :props="{ label: 'name', children: 'children' }" placeholder="请选择部门" />
              </div>
              <div class="scope-picker__item">
                <label>人员</label>
                <el-select v-model="form.editScope.userIds" multiple collapse-tags collapse-tags-tooltip filterable class="full-width" placeholder="请选择人员">
                  <el-option v-for="item in lookup.users" :key="item.id" :label="`${item.displayName || item.name}（ID:${item.id}）`" :value="item.id" />
                </el-select>
              </div>
            </div>
          </section>
        </div>

        <div class="field-section">
          <div class="field-section__head">
            <div>
              <h4>字段权限</h4>
              <p>未配置的字段默认可见且可编辑；隐藏字段会自动取消编辑权限。</p>
            </div>
          </div>

          <el-empty v-if="!selectedForms.length" description="请先选择关联表单" :image-size="72" />

          <div v-else class="field-groups">
            <section v-for="formItem in selectedForms" :key="formItem.id" class="field-group">
              <div class="field-group__title">
                <strong>{{ formItem.name }}</strong>
                <span>{{ formItem.processName }}</span>
              </div>
              <el-table :data="fieldPermissionRows(formItem.id)" border>
                <el-table-column prop="label" label="字段名称" min-width="180" />
                <el-table-column prop="controlType" label="控件类型" width="120" />
                <el-table-column label="可见" width="120" align="center">
                  <template #default="{ row }">
                    <el-switch v-model="row.visible" @change="handleFieldVisibleChange(row)" />
                  </template>
                </el-table-column>
                <el-table-column label="可编辑" width="120" align="center">
                  <template #default="{ row }">
                    <el-switch v-model="row.editable" :disabled="row.visible === false" />
                  </template>
                </el-table-column>
              </el-table>
            </section>
          </div>
        </div>
      </el-card>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { validateElForm } from '@/utils/form'

type ScopeValue = {
  roleIds: number[]
  deptIds: number[]
  userIds: number[]
}

type FieldPermissionRow = {
  formId: number
  fieldKey: string
  label: string
  controlType: string
  visible: boolean
  editable: boolean
}

const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)
const saving = ref(false)
const isEdit = computed(() => Boolean(route.params.id))

const lookup = reactive({
  modules: [] as any[],
  forms: [] as any[],
  roles: [] as any[],
  depts: [] as any[],
  users: [] as any[]
})

function createEmptyScope(): ScopeValue {
  return {
    roleIds: [],
    deptIds: [],
    userIds: []
  }
}

const form = reactive({
  name: '',
  code: '',
  description: '',
  moduleCode: 'GENERAL',
  formIds: [] as number[],
  enabled: true,
  visibleScope: createEmptyScope(),
  manageScope: createEmptyScope(),
  submitScope: createEmptyScope(),
  editScope: createEmptyScope(),
  fieldPermissions: [] as FieldPermissionRow[]
})

const rules = reactive({
  name: [{ required: true, message: '请输入模板名称', trigger: 'blur' }],
  code: [
    { required: true, message: '请输入模板编码', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_:-]{2,64}$/, message: '模板编码仅支持字母、数字、下划线、中划线、冒号', trigger: 'blur' }
  ],
  moduleCode: [{ required: true, message: '请选择业务模块', trigger: 'change' }],
  formIds: [{ type: 'array', required: true, min: 1, message: '请至少选择一个关联表单', trigger: 'change' }]
})

const filteredForms = computed(() => {
  const selectedIds = new Set(form.formIds)
  return lookup.forms
    .filter(item => !form.moduleCode || item.moduleCode === form.moduleCode || selectedIds.has(item.id))
    .sort((left, right) => {
      const leftSelected = selectedIds.has(left.id) ? 0 : 1
      const rightSelected = selectedIds.has(right.id) ? 0 : 1
      if (leftSelected !== rightSelected) {
        return leftSelected - rightSelected
      }
      return String(left.name || '').localeCompare(String(right.name || ''), 'zh-CN')
    })
})
const availableFormsForCurrentModule = computed(() =>
  lookup.forms.filter(item => !form.moduleCode || item.moduleCode === form.moduleCode)
)

const selectedForms = computed(() => {
  const selected = new Set(form.formIds)
  return lookup.forms.filter(item => selected.has(item.id))
})
const moduleLabelMap = computed(() => new Map((lookup.modules || []).map(item => [item.value, item.label])))

const resetForm = () => {
  form.name = ''
  form.code = ''
  form.description = ''
  form.moduleCode = 'GENERAL'
  form.formIds = []
  form.enabled = true
  form.visibleScope = createEmptyScope()
  form.manageScope = createEmptyScope()
  form.submitScope = createEmptyScope()
  form.editScope = createEmptyScope()
  form.fieldPermissions = []
}

const normalizeScope = (scope?: any): ScopeValue => ({
  roleIds: Array.isArray(scope?.roleIds) ? scope.roleIds : [],
  deptIds: Array.isArray(scope?.deptIds) ? scope.deptIds : [],
  userIds: Array.isArray(scope?.userIds) ? scope.userIds : []
})

const syncFieldPermissions = () => {
  const formMap = new Map(selectedForms.value.map(item => [item.id, item]))
  const oldMap = new Map(form.fieldPermissions.map(item => [`${item.formId}:${item.fieldKey}`, item]))
  const nextRows: FieldPermissionRow[] = []
  formMap.forEach(item => {
    ;(item.fields || []).forEach((field: any) => {
      const key = `${item.id}:${field.fieldKey}`
      const current = oldMap.get(key)
      nextRows.push({
        formId: item.id,
        fieldKey: field.fieldKey,
        label: field.label,
        controlType: field.controlType,
        visible: current?.visible !== false,
        editable: current?.visible === false ? false : current?.editable !== false
      })
    })
  })
  form.fieldPermissions = nextRows
}

const formOptionLabel = (item: any) => {
  const moduleLabel = moduleLabelMap.value.get(item.moduleCode) || item.moduleCode || '未分类'
  return `${item.name}（${item.processName} / ${moduleLabel} / ID:${item.id}）`
}

const handleModuleChange = () => {
  const allowedIds = new Set(availableFormsForCurrentModule.value.map(item => item.id))
  const removed = form.formIds.filter(id => !allowedIds.has(id))
  if (!removed.length) {
    syncFieldPermissions()
    return
  }
  form.formIds = form.formIds.filter(id => allowedIds.has(id))
  syncFieldPermissions()
  const removedNames = lookup.forms
    .filter(item => removed.includes(item.id))
    .map(item => item.name)
  ElMessage.warning(`已移除不属于当前业务模块的关联表单：${removedNames.join('、')}`)
}

const fieldPermissionRows = (formId: number) =>
  form.fieldPermissions.filter(item => item.formId === formId)

const handleFieldVisibleChange = (row: FieldPermissionRow) => {
  if (row.visible === false) {
    row.editable = false
  }
}

const loadLookup = async () => {
  const res = await request.get('/api/approvals/config/lookup')
  const data = res?.data?.data || {}
  lookup.modules = data.modules || []
  lookup.forms = data.forms || []
  lookup.roles = data.roles || []
  lookup.depts = data.depts || []
  lookup.users = data.users || []
}

const loadDetail = async () => {
  if (!isEdit.value) {
    syncFieldPermissions()
    return
  }
  const res = await request.get(`/api/approvals/config/${route.params.id}`)
  const detail = res?.data?.data?.detail || {}
  form.name = detail.name || ''
  form.code = detail.code || ''
  form.description = detail.description || ''
  form.moduleCode = detail.moduleCode || 'GENERAL'
  form.formIds = detail.formIds || []
  form.enabled = detail.enabled !== false
  form.visibleScope = normalizeScope(detail.visibleScope)
  form.manageScope = normalizeScope(detail.manageScope)
  form.submitScope = normalizeScope(detail.submitScope)
  form.editScope = normalizeScope(detail.editScope)
  syncFieldPermissions()
  const permissionMap = new Map((detail.fieldPermissions || []).map((item: any) => [`${item.formId}:${item.fieldKey}`, item]))
  form.fieldPermissions.forEach(item => {
    const current = permissionMap.get(`${item.formId}:${item.fieldKey}`)
    if (current) {
      item.visible = current.visible !== false
      item.editable = current.visible === false ? false : current.editable !== false
    }
  })
}

const loadData = async () => {
  loading.value = true
  try {
    await loadLookup()
    resetForm()
    await loadDetail()
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.msg || error?.message || '审批模板数据加载失败')
  } finally {
    loading.value = false
  }
}

const submit = async () => {
  const valid = await validateElForm(formRef.value, '请先完善审批模板信息')
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      code: form.code.trim(),
      description: form.description?.trim() || undefined,
      moduleCode: form.moduleCode,
      formIds: form.formIds,
      enabled: form.enabled,
      visibleScope: form.visibleScope,
      manageScope: form.manageScope,
      submitScope: form.submitScope,
      editScope: form.editScope,
      fieldPermissions: form.fieldPermissions.map(item => ({
        formId: item.formId,
        fieldKey: item.fieldKey,
        visible: item.visible !== false,
        editable: item.visible !== false && item.editable !== false
      }))
    }
    const res = isEdit.value
      ? await request.put(`/api/approvals/config/${route.params.id}`, payload)
      : await request.post('/api/approvals/config', payload)
    if (res?.data?.code === 200) {
      ElMessage.success('审批模板已保存')
      router.push('/system/approvals/config')
      return
    }
    ElMessage.error(res?.data?.msg || '保存失败')
  } finally {
    saving.value = false
  }
}

const goBack = () => {
  router.push('/system/approvals/config')
}

onMounted(async () => {
  await loadData()
})
</script>

<style scoped>
.approval-config-editor {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 30px;
  border-radius: 24px;
  background:
    radial-gradient(circle at top left, rgba(52, 120, 246, 0.18), transparent 30%),
    linear-gradient(135deg, #f7fbff, #eef4ff 48%, #f8fafc 100%);
  border: 1px solid #d5e1ff;
}

.hero-copy {
  max-width: 820px;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #3565c6;
}

.hero-copy h1,
.section-head h3 {
  margin: 0;
  color: #17324d;
}

.hero-copy p:last-child,
.section-head p,
.field-group__title span {
  color: #66758a;
}

.hero-actions,
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.editor-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.full-width {
  width: 100%;
}

.permission-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.permission-block,
.field-group {
  padding: 16px;
  border-radius: 18px;
  border: 1px solid #e6ecfb;
  background: #fbfcff;
}

.permission-block h4,
.field-section__head h4 {
  margin: 0 0 12px;
  color: #17324d;
}

.scope-picker,
.scope-picker__item,
.field-section,
.field-groups {
  display: flex;
  flex-direction: column;
}

.scope-picker,
.field-section,
.field-groups {
  gap: 12px;
}

.scope-picker__item {
  gap: 8px;
}

.scope-picker__item label {
  font-size: 13px;
  color: #606266;
}

.field-section__head {
  margin-top: 8px;
  margin-bottom: 12px;
}

.field-group__title {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

@media (max-width: 960px) {
  .page-hero,
  .hero-actions,
  .permission-grid {
    flex-direction: column;
    grid-template-columns: 1fr;
    align-items: flex-start;
  }
}
</style>
