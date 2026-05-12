<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <div class="toolbar-copy">
          <strong>当前租户下的组织架构</strong>
          <span>支持内部/外部组织统一管理、架构图可视化和层级拖拽调整。</span>
        </div>
        <div class="toolbar-actions">
          <el-select v-model="categoryFilter" size="small" class="category-filter">
            <el-option label="全部组织" value="ALL" />
            <el-option label="内部组织" value="INTERNAL" />
            <el-option label="外部组织" value="EXTERNAL" />
          </el-select>
          <el-radio-group v-model="viewMode" size="small">
            <el-radio-button value="tree">组织树</el-radio-button>
            <el-radio-button value="chart">组织架构图</el-radio-button>
          </el-radio-group>
          <el-button v-if="hasPerm('dept:create')" type="primary" @click="openCreate(null)">新增组织</el-button>
        </div>
      </div>
    </template>

    <el-table
      v-if="viewMode === 'tree'"
      v-loading="loading"
      :data="filteredTreeData"
      row-key="id"
      default-expand-all
      border
      :tree-props="{ children: 'children' }"
    >
      <el-table-column prop="name" label="组织名称" min-width="220" />
      <el-table-column label="组织类别" width="110">
        <template #default="{ row }">
          <el-tag size="small" :type="row.orgCategory === 'EXTERNAL' ? 'warning' : 'primary'" effect="plain">
            {{ row.orgCategory === 'EXTERNAL' ? '外部' : '内部' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="组织类型" min-width="150">
        <template #default="{ row }">{{ orgTypeLabel(row.orgType) }}</template>
      </el-table-column>
      <el-table-column label="负责人/对接人" min-width="180">
        <template #default="{ row }">{{ row.orgCategory === 'EXTERNAL' ? (row.externalContactName || '-') : (row.leaderName || '-') }}</template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="90" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button v-if="hasPerm('dept:create') && row.orgCategory !== 'EXTERNAL'" link type="primary" @click="openCreate(row)">新增下级</el-button>
          <el-button v-if="hasPerm('dept:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="hasPerm('dept:status')" link type="warning" @click="toggleStatus(row)">{{ row.enabled ? '停用' : '启用' }}</el-button>
          <el-button v-if="hasPerm('dept:delete')" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div v-else v-loading="loading" class="chart-panel">
      <div class="chart-head">
        <div>
          <strong>组织架构图</strong>
          <p>支持折叠/展开、拖拽调整上下级关系，区分内部/外部组织展示。</p>
        </div>
        <el-button link type="primary" @click="toggleAllCollapsed">
          {{ collapsedIds.length ? '全部展开' : '全部折叠' }}
        </el-button>
      </div>

      <DeptOrgChart
        :nodes="filteredTreeData"
        :collapsed-ids="collapsedIds"
        :dragging-id="draggingDeptId"
        @toggle="toggleCollapsed"
        @edit="openEdit"
        @create-child="openCreate"
        @move="handleChartMove"
        @drag-start="draggingDeptId = $event"
        @root-drop="moveToRoot"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑组织' : '新增组织'" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="组织类别" prop="orgCategory">
          <el-radio-group v-model="form.orgCategory">
            <el-radio-button value="INTERNAL">内部组织</el-radio-button>
            <el-radio-button value="EXTERNAL">外部组织</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="组织类型" prop="orgType">
          <el-select v-model="form.orgType" class="full-width">
            <el-option
              v-for="item in orgTypeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="上级组织">
          <el-tree-select
            v-model="form.parentId"
            :data="parentOptions"
            check-strictly
            clearable
            node-key="id"
            :props="{ label: 'name', children: 'children', value: 'id' }"
          />
        </el-form-item>
        <el-form-item label="组织名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item v-if="isInternalForm" label="组织负责人">
          <el-select v-model="form.leaderUserId" clearable filterable class="full-width" placeholder="请选择内部负责人">
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="`${user.name} / ${user.deptName || '-'}`"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="!isInternalForm" label="对接人">
          <el-input v-model="form.externalContactName" maxlength="64" placeholder="请输入对接人姓名" />
        </el-form-item>
        <el-form-item v-if="!isInternalForm" label="联系电话">
          <el-input v-model="form.externalContactPhone" maxlength="32" placeholder="请输入联系电话" />
        </el-form-item>
        <el-form-item v-if="!isInternalForm" label="信用代码">
          <el-input v-model="form.creditCode" maxlength="64" placeholder="请输入统一社会信用代码" />
        </el-form-item>
        <el-form-item v-if="!isInternalForm" label="资质等级">
          <el-input v-model="form.qualificationLevel" maxlength="64" placeholder="请输入资质等级" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import type { FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasPerm } from '@/utils/auth'
import { validateElForm } from '@/utils/form'
import DeptOrgChart from '@/components/system/DeptOrgChart.vue'

const loading = ref(false)
const dialogVisible = ref(false)
const treeData = ref<any[]>([])
const userOptions = ref<any[]>([])
const categoryFilter = ref<'ALL' | 'INTERNAL' | 'EXTERNAL'>('ALL')
const viewMode = ref<'tree' | 'chart'>('tree')
const collapsedIds = ref<number[]>([])
const draggingDeptId = ref<number | null>(null)
const formRef = ref()
const orgTypeMap: Record<string, string> = {
  GROUP: '集团',
  BRANCH_COMPANY: '分公司/子公司',
  FUNCTIONAL_DEPT: '职能部门',
  PROJECT_TEAM: '项目部/项目组',
  CONSTRUCTION_UNIT: '施工单位',
  SUPERVISION_UNIT: '监理单位',
  SUPPLIER: '供应商'
}
const internalParentRules: Record<string, string[]> = {
  GROUP: [],
  BRANCH_COMPANY: ['GROUP'],
  FUNCTIONAL_DEPT: ['GROUP', 'BRANCH_COMPANY'],
  PROJECT_TEAM: ['GROUP', 'BRANCH_COMPANY', 'FUNCTIONAL_DEPT']
}
const externalAllowedParentTypes = ['GROUP', 'BRANCH_COMPANY', 'PROJECT_TEAM']

const form = reactive({
  id: null as number | null,
  orgCategory: 'INTERNAL' as 'INTERNAL' | 'EXTERNAL',
  orgType: 'FUNCTIONAL_DEPT' as string,
  parentId: 0 as number,
  name: '',
  leaderUserId: undefined as number | undefined,
  externalContactName: '',
  externalContactPhone: '',
  creditCode: '',
  qualificationLevel: '',
  sort: 0,
  enabled: true
})

const rules = reactive<FormRules>({
  orgCategory: [{ required: true, message: '请选择组织类别', trigger: 'change' }],
  orgType: [{ required: true, message: '请选择组织类型', trigger: 'change' }],
  name: [{ required: true, message: '请输入组织名称', trigger: 'blur' }]
})

const isInternalForm = computed(() => form.orgCategory === 'INTERNAL')

const orgTypeOptions = computed(() =>
  (form.orgCategory === 'INTERNAL'
    ? [
        { value: 'GROUP', label: '集团' },
        { value: 'BRANCH_COMPANY', label: '分公司/子公司' },
        { value: 'FUNCTIONAL_DEPT', label: '职能部门' },
        { value: 'PROJECT_TEAM', label: '项目部/项目组' }
      ]
    : [
        { value: 'CONSTRUCTION_UNIT', label: '施工单位' },
        { value: 'SUPERVISION_UNIT', label: '监理单位' },
        { value: 'SUPPLIER', label: '供应商' }
      ])
)

const filteredTreeData = computed(() => filterTreeByCategory(treeData.value, categoryFilter.value))
const allowedParentTypes = computed(() =>
  form.orgCategory === 'INTERNAL'
    ? (internalParentRules[form.orgType] || [])
    : externalAllowedParentTypes
)
const canSelectRoot = computed(() => form.orgCategory === 'INTERNAL' && form.orgType === 'GROUP')
const parentOptions = computed(() => {
  const candidates = filterTreeByAllowedParentType(treeData.value, allowedParentTypes.value)
  return canSelectRoot.value
    ? [{ id: 0, name: '顶级组织', children: candidates }]
    : candidates
})

const resetForm = () => {
  form.id = null
  form.orgCategory = 'INTERNAL'
  form.orgType = 'FUNCTIONAL_DEPT'
  form.parentId = 0
  form.name = ''
  form.leaderUserId = undefined
  form.externalContactName = ''
  form.externalContactPhone = ''
  form.creditCode = ''
  form.qualificationLevel = ''
  form.sort = 0
  form.enabled = true
}

const collectCollapsibleIds = (nodes: any[] = []) =>
  nodes.flatMap(node => {
    const childIds = collectCollapsibleIds(node.children || [])
    return Array.isArray(node.children) && node.children.length
      ? [node.id, ...childIds]
      : childIds
  })

const findDeptNode = (nodes: any[], id: number): any | null => {
  for (const node of nodes || []) {
    if (node.id === id) {
      return node
    }
    const matched = findDeptNode(node.children || [], id)
    if (matched) {
      return matched
    }
  }
  return null
}

const filterTreeByCategory = (nodes: any[] = [], category: 'ALL' | 'INTERNAL' | 'EXTERNAL') => {
  if (category === 'ALL') {
    return nodes
  }
  const walk = (items: any[]): any[] =>
    items
      .map(item => {
        const children = walk(item.children || [])
        const matched = item.orgCategory === category
        if (!matched && !children.length) {
          return null
        }
        return {
          ...item,
          children
        }
      })
      .filter(Boolean) as any[]
  return walk(nodes)
}

const filterTreeByAllowedParentType = (nodes: any[] = [], allowedTypes: string[]) => {
  const walk = (items: any[]): any[] =>
    items
      .map(item => {
        if (form.id && item.id === form.id) {
          return null
        }
        const children = walk(item.children || [])
        const allowed = item.orgCategory === 'INTERNAL' && allowedTypes.includes(item.orgType)
        if (!allowed && !children.length) {
          return null
        }
        return { ...item, children }
      })
      .filter(Boolean) as any[]
  return walk(nodes)
}

const orgTypeLabel = (orgType: string) => orgTypeMap[orgType] || '-'

watch(
  () => form.orgCategory,
  value => {
    const optionValues = (value === 'INTERNAL'
      ? ['GROUP', 'BRANCH_COMPANY', 'FUNCTIONAL_DEPT', 'PROJECT_TEAM']
      : ['CONSTRUCTION_UNIT', 'SUPERVISION_UNIT', 'SUPPLIER'])
    if (!optionValues.includes(form.orgType)) {
      form.orgType = optionValues[0]
    }
    if (value === 'INTERNAL') {
      form.externalContactName = ''
      form.externalContactPhone = ''
      form.creditCode = ''
      form.qualificationLevel = ''
    } else {
      form.leaderUserId = undefined
    }
  }
)

const loadTree = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/system/depts/tree')
    treeData.value = res?.data?.data?.list || []
    userOptions.value = res?.data?.data?.users || []
    collapsedIds.value = collectCollapsibleIds(treeData.value)
  } finally {
    loading.value = false
  }
}

const openCreate = (parent: any | null) => {
  resetForm()
  form.parentId = parent?.id || 0
  if (parent?.orgCategory === 'EXTERNAL') {
    form.orgCategory = 'EXTERNAL'
    form.orgType = 'SUPPLIER'
  } else if (parent?.orgType === 'GROUP') {
    form.orgType = 'BRANCH_COMPANY'
  } else if (parent?.orgType === 'BRANCH_COMPANY') {
    form.orgType = 'FUNCTIONAL_DEPT'
  } else if (parent?.orgType === 'FUNCTIONAL_DEPT') {
    form.orgType = 'PROJECT_TEAM'
  }
  if (parent && !allowedParentTypes.value.includes(parent.orgType)) {
    form.parentId = canSelectRoot.value ? 0 : (parentOptions.value[0]?.id || 0)
  }
  if (!canSelectRoot.value && form.parentId === 0) {
    form.parentId = parentOptions.value[0]?.id || 0
  }
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const openEdit = (row: any) => {
  form.id = row.id
  form.orgCategory = row.orgCategory || 'INTERNAL'
  form.orgType = row.orgType || 'FUNCTIONAL_DEPT'
  form.parentId = row.parentId || 0
  form.name = row.name
  form.leaderUserId = row.leaderUserId || undefined
  form.externalContactName = row.externalContactName || ''
  form.externalContactPhone = row.externalContactPhone || ''
  form.creditCode = row.creditCode || ''
  form.qualificationLevel = row.qualificationLevel || ''
  form.sort = row.sort || 0
  form.enabled = row.enabled
  if (!canSelectRoot.value && form.parentId === 0) {
    form.parentId = parentOptions.value[0]?.id || 0
  }
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const submit = async () => {
  const valid = await validateElForm(formRef.value, '请完善组织信息后再保存')
  if (!valid) {
    return
  }
  const payload = {
    orgCategory: form.orgCategory,
    orgType: form.orgType,
    parentId: form.parentId || 0,
    name: form.name.trim(),
    leaderUserId: form.orgCategory === 'INTERNAL' ? form.leaderUserId : undefined,
    externalContactName: form.orgCategory === 'EXTERNAL' ? form.externalContactName.trim() : undefined,
    externalContactPhone: form.orgCategory === 'EXTERNAL' ? form.externalContactPhone.trim() : undefined,
    creditCode: form.orgCategory === 'EXTERNAL' ? form.creditCode.trim() : undefined,
    qualificationLevel: form.orgCategory === 'EXTERNAL' ? form.qualificationLevel.trim() : undefined,
    sort: form.sort,
    enabled: form.enabled
  }
  const res = form.id
    ? await request.put(`/api/system/depts/${form.id}`, payload)
    : await request.post('/api/system/depts', payload)
  if (res.data.code === 200) {
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadTree()
    return
  }
  ElMessage.error(res.data.msg || '保存失败')
}

const toggleStatus = async (row: any) => {
  const res = await request.put(`/api/system/depts/${row.id}/status`, { enabled: !row.enabled })
  if (res.data.code === 200) {
    ElMessage.success('状态已更新')
    loadTree()
    return
  }
  ElMessage.error(res.data.msg || '操作失败')
}

const remove = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确认删除组织“${row.name}”吗？`, '删除提示', { type: 'warning' })
    const res = await request.delete(`/api/system/depts/${row.id}`)
    if (res.data.code === 200) {
      ElMessage.success('删除成功')
      loadTree()
      return
    }
    ElMessage.error(res.data.msg || '删除失败')
  } catch {
    // noop
  }
}

const toggleCollapsed = (id: number) => {
  collapsedIds.value = collapsedIds.value.includes(id)
    ? collapsedIds.value.filter(item => item !== id)
    : [...collapsedIds.value, id]
}

const toggleAllCollapsed = () => {
  collapsedIds.value = collapsedIds.value.length ? [] : collectCollapsibleIds(filteredTreeData.value)
}

const moveDept = async (deptId: number, parentId: number) => {
  const node = findDeptNode(treeData.value, deptId)
  if (!node) {
    return
  }
  const payload = {
    orgCategory: node.orgCategory || 'INTERNAL',
    orgType: node.orgType || 'FUNCTIONAL_DEPT',
    parentId,
    name: node.name,
    leaderUserId: node.orgCategory === 'EXTERNAL' ? undefined : (node.leaderUserId || undefined),
    externalContactName: node.orgCategory === 'EXTERNAL' ? (node.externalContactName || '') : undefined,
    externalContactPhone: node.orgCategory === 'EXTERNAL' ? (node.externalContactPhone || '') : undefined,
    creditCode: node.orgCategory === 'EXTERNAL' ? (node.creditCode || '') : undefined,
    qualificationLevel: node.orgCategory === 'EXTERNAL' ? (node.qualificationLevel || '') : undefined,
    sort: node.sort || 0,
    enabled: node.enabled !== false
  }
  const res = await request.put(`/api/system/depts/${deptId}`, payload)
  if (res?.data?.code === 200) {
    ElMessage.success('组织层级已更新')
    draggingDeptId.value = null
    await loadTree()
    return
  }
  ElMessage.error(res?.data?.msg || '层级调整失败')
}

const handleChartMove = async ({ dragId, targetId }: { dragId: number | null; targetId: number }) => {
  if (!dragId || dragId === targetId) {
    return
  }
  await moveDept(dragId, targetId)
}

const moveToRoot = async (dragId: number | null) => {
  if (!dragId) {
    return
  }
  await moveDept(dragId, 0)
}

onMounted(loadTree)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.toolbar-copy {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.toolbar-copy strong {
  color: #1f2937;
}

.toolbar-copy span {
  color: #6b7280;
  font-size: 13px;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.category-filter {
  width: 120px;
}

.chart-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.chart-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px;
  border: 1px solid #dbe5f2;
  border-radius: 18px;
  background: linear-gradient(135deg, #fbfdff, #f4f8ff 72%);
}

.chart-head strong {
  color: #1f2937;
}

.chart-head p {
  margin: 6px 0 0;
  color: #6b7280;
  font-size: 13px;
}

.full-width {
  width: 100%;
}
</style>
