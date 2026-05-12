<template>
  <div class="project-list-page">
    <section class="page-hero">
      <div class="hero-copy">
        <p class="hero-kicker">Project Center</p>
        <h1>项目管理</h1>
        <p>按照租户、部门、角色权限展示可见项目，支持列表筛选、详情查看、项目新增编辑与按钮级权限控制。</p>
      </div>
      <div class="hero-actions">
        <el-button @click="loadList">刷新列表</el-button>
        <el-button v-if="hasPerm('project:create')" type="primary" @click="openCreate">新增项目</el-button>
      </div>
    </section>

    <section class="summary-grid">
      <article v-for="item in summaryCards" :key="item.label" class="summary-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.tip }}</small>
      </article>
    </section>

    <el-card shadow="never" class="filter-card">
      <template #header>
        <div class="card-head">
          <div>
            <h3>筛选条件</h3>
            <p>组合项目名称、编码、阶段、类型、客户、负责人、成员快速定位目标项目。</p>
          </div>
        </div>
      </template>

      <el-form label-width="88px" class="filter-form">
        <div class="filter-grid">
          <el-form-item label="综合搜索">
            <el-input v-model="filters.keyword" clearable placeholder="项目名称 / 编码 / 地址 / 客户" @keyup.enter="loadList" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'name')" label="项目名称">
            <el-input v-model="filters.name" clearable placeholder="请输入项目名称" @keyup.enter="loadList" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'code')" label="项目编码">
            <el-input v-model="filters.code" clearable placeholder="请输入项目编码" @keyup.enter="loadList" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'stage')" label="项目阶段">
            <el-select v-model="filters.stage" clearable placeholder="全部阶段">
              <el-option v-for="item in lookup.stages" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'projectType')" label="项目类型">
            <el-select v-model="filters.projectType" clearable placeholder="全部类型">
              <el-option v-for="item in lookup.projectTypes" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'customerName')" label="客户名称">
            <el-input v-model="filters.customerName" clearable placeholder="请输入客户名称" @keyup.enter="loadList" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'managerId')" label="负责人">
            <el-input v-model="filters.manager" clearable placeholder="请输入负责人" @keyup.enter="loadList" />
          </el-form-item>
          <el-form-item v-if="canViewField('project_member', 'userId')" label="项目成员">
            <el-input v-model="filters.member" clearable placeholder="请输入项目成员" @keyup.enter="loadList" />
          </el-form-item>
        </div>
      </el-form>

      <div class="filter-actions">
        <el-button type="primary" @click="loadList">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>
    </el-card>

    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-head">
          <div>
            <h3>项目列表</h3>
            <p>当前共 {{ total }} 个项目</p>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" :data="list" border stripe class="project-table">
        <el-table-column v-if="canViewField('project', 'code')" prop="code" label="项目编号" min-width="150" />
        <el-table-column v-if="canViewField('project', 'name')" label="项目名称" min-width="240">
          <template #default="{ row }">
            <button class="name-link" type="button" @click="openDetail(row)">
              <strong>{{ row.name }}</strong>
              <span>{{ row.region || row.location || '未配置区域' }}</span>
            </button>
          </template>
        </el-table-column>
        <el-table-column v-if="canViewField('project', 'stage')" label="阶段" width="130">
          <template #default="{ row }">
            <el-tag round effect="light">{{ optionLabel(lookup.stages, row.stage) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="canViewField('project', 'projectType')" label="类型" min-width="130">
          <template #default="{ row }">{{ optionLabel(lookup.projectTypes, row.projectType) }}</template>
        </el-table-column>
        <el-table-column v-if="canViewField('project', 'customerName')" prop="customerName" label="客户" min-width="150" />
        <el-table-column v-if="canViewField('project', 'progressPercent')" label="进度" min-width="180">
          <template #default="{ row }">
            <div class="progress-cell">
              <span>{{ row.progressPercent }}%</span>
              <el-progress :percentage="row.progressPercent" :stroke-width="8" :show-text="false" :color="progressColor(row.progressPercent)" />
            </div>
          </template>
        </el-table-column>
        <el-table-column v-if="canViewField('project', 'managerId')" prop="managerName" label="负责人" min-width="120" />
        <el-table-column v-if="canViewField('project_member', 'userId')" label="成员" min-width="220">
          <template #default="{ row }">
            <span class="member-text">{{ row.memberNames || `共 ${row.memberCount} 人` }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="canViewField('project', 'status')" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" round>{{ optionLabel(lookup.statuses, row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="hasPerm('project:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="hasPerm('project:delete')" link type="danger" @click="removeProject(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="920px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px" class="project-form">
        <div class="form-grid">
          <el-form-item v-if="canViewField('project', 'name')" label="项目名称" prop="name">
            <el-input v-model="form.name" :disabled="!canEditField('project', 'name')" maxlength="200" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'shortName')" label="项目简称">
            <el-input v-model="form.shortName" :disabled="!canEditField('project', 'shortName')" maxlength="100" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'code')" label="项目编码" prop="code">
            <el-input v-model="form.code" :disabled="!canEditField('project', 'code')" maxlength="64" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'deptId')" label="所属部门" prop="deptId">
            <el-tree-select
              v-model="form.deptId"
              :data="lookup.depts"
              node-key="id"
              check-strictly
              clearable
              default-expand-all
              :disabled="!canEditField('project', 'deptId')"
              :props="{ label: 'name', children: 'children', value: 'id' }"
            />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'managerId')" label="项目负责人">
            <el-select v-model="form.managerId" clearable filterable :disabled="!canEditField('project', 'managerId')">
              <el-option
                v-for="user in lookup.users"
                :key="user.id"
                :label="`${user.displayName} / ${user.deptName}（ID:${user.id}）`"
                :value="user.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'customerName')" label="客户名称">
            <el-input v-model="form.customerName" :disabled="!canEditField('project', 'customerName')" maxlength="120" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'projectType')" label="项目类型" prop="projectType">
            <el-select v-model="form.projectType" :disabled="!canEditField('project', 'projectType')">
              <el-option v-for="item in lookup.projectTypes" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'region')" label="项目区域">
            <el-input v-model="form.region" :disabled="!canEditField('project', 'region')" maxlength="120" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'location')" label="项目地址">
            <el-input v-model="form.location" :disabled="!canEditField('project', 'location')" maxlength="255" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'status')" label="项目状态" prop="status">
            <el-select v-model="form.status" :disabled="!canEditField('project', 'status')">
              <el-option v-for="item in lookup.statuses" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'stage')" label="当前阶段" prop="stage">
            <el-select v-model="form.stage" :disabled="!canEditField('project', 'stage')">
              <el-option v-for="item in lookup.stages" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'progressPercent')" label="完成进度" prop="progressPercent">
            <el-input-number v-model="form.progressPercent" :disabled="!canEditField('project', 'progressPercent')" :min="0" :max="100" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'riskLevel')" label="风险等级" prop="riskLevel">
            <el-select v-model="form.riskLevel" :disabled="!canEditField('project', 'riskLevel')">
              <el-option v-for="item in lookup.riskLevels" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'contractAmount')" label="合同金额">
            <el-input-number v-model="form.contractAmount" :disabled="!canEditField('project', 'contractAmount')" :min="0" :step="10000" :precision="2" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'safeDays')" label="安全天数">
            <el-input-number v-model="form.safeDays" :disabled="!canEditField('project', 'safeDays')" :min="0" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'startDate')" label="开工日期">
            <el-date-picker v-model="form.startDate" :disabled="!canEditField('project', 'startDate')" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'plannedEndDate')" label="计划完工">
            <el-date-picker v-model="form.plannedEndDate" :disabled="!canEditField('project', 'plannedEndDate')" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'actualEndDate')" label="实际完工">
            <el-date-picker v-model="form.actualEndDate" :disabled="!canEditField('project', 'actualEndDate')" type="date" value-format="YYYY-MM-DD" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'constructionUnit')" label="建设单位">
            <el-input v-model="form.constructionUnit" :disabled="!canEditField('project', 'constructionUnit')" maxlength="200" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'supervisionUnit')" label="监理单位">
            <el-input v-model="form.supervisionUnit" :disabled="!canEditField('project', 'supervisionUnit')" maxlength="200" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'builderUnit')" label="施工单位">
            <el-input v-model="form.builderUnit" :disabled="!canEditField('project', 'builderUnit')" maxlength="200" />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'overview')" label="项目说明" class="wide">
            <el-input v-model="form.overview" :disabled="!canEditField('project', 'overview')" type="textarea" :rows="4" maxlength="500" show-word-limit />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { canEditField, canViewField, hasPerm } from '@/utils/auth'
import { validateElForm } from '@/utils/form'

interface OptionItem {
  value: string
  label: string
}

interface LookupUser {
  id: number
  displayName: string
  deptName: string
}

interface ProjectRow {
  id: number
  name: string
  shortName: string
  code: string
  status: string
  stage: string
  projectType: string
  customerName: string
  region: string
  location: string
  progressPercent: number
  riskLevel: string
  managerId: number
  managerName: string
  memberCount: number
  memberNames: string
  createTime: string
}

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const total = ref(0)
const dialogVisible = ref(false)
const formRef = ref()
const list = ref<ProjectRow[]>([])

const filters = reactive({
  keyword: '',
  name: '',
  code: '',
  stage: '',
  projectType: '',
  customerName: '',
  manager: '',
  member: ''
})

const lookup = reactive({
  depts: [] as any[],
  users: [] as LookupUser[],
  statuses: [] as OptionItem[],
  stages: [] as OptionItem[],
  riskLevels: [] as OptionItem[],
  projectTypes: [] as OptionItem[]
})

const form = reactive({
  id: null as number | null,
  deptId: undefined as number | undefined,
  managerId: undefined as number | undefined,
  name: '',
  shortName: '',
  code: '',
  location: '',
  customerName: '',
  projectType: 'GENERAL',
  region: '',
  status: 'PLAN',
  stage: 'PLAN',
  progressPercent: 0,
  riskLevel: 'LOW',
  overview: '',
  contractAmount: 0,
  constructionUnit: '',
  supervisionUnit: '',
  builderUnit: '',
  startDate: '',
  plannedEndDate: '',
  actualEndDate: '',
  safeDays: 0
})

const rules = {
  name: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入项目编码', trigger: 'blur' }],
  deptId: [{ required: true, message: '请选择所属部门', trigger: 'change' }],
  projectType: [{ required: true, message: '请选择项目类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择项目状态', trigger: 'change' }],
  stage: [{ required: true, message: '请选择项目阶段', trigger: 'change' }],
  progressPercent: [{ required: true, message: '请输入项目进度', trigger: 'change' }],
  riskLevel: [{ required: true, message: '请选择风险等级', trigger: 'change' }]
}

const dialogTitle = computed(() => (form.id ? '编辑项目' : '新增项目'))

const summaryCards = computed(() => {
  const completed = list.value.filter(item => item.status === 'COMPLETED').length
  const ongoing = list.value.filter(item => item.status === 'ONGOING').length
  const avgProgress = list.value.length
    ? Math.round(list.value.reduce((sum, item) => sum + Number(item.progressPercent || 0), 0) / list.value.length)
    : 0

  return [
    { label: '项目总数', value: total.value, tip: '当前筛选结果' },
    { label: '进行中', value: ongoing, tip: '按当前权限可见' },
    { label: '已完成', value: completed, tip: '含已验收项目' },
    { label: '平均进度', value: `${avgProgress}%`, tip: '整体推进情况' }
  ]
})

const normalizeDeptTree = (nodes: any[]): any[] =>
  nodes.map(node => ({
    id: node.id,
    name: node.name,
    children: normalizeDeptTree(node.children || [])
  }))

const resetForm = () => {
  form.id = null
  form.deptId = undefined
  form.managerId = undefined
  form.name = ''
  form.shortName = ''
  form.code = ''
  form.location = ''
  form.customerName = ''
  form.projectType = 'GENERAL'
  form.region = ''
  form.status = 'PLAN'
  form.stage = 'PLAN'
  form.progressPercent = 0
  form.riskLevel = 'LOW'
  form.overview = ''
  form.contractAmount = 0
  form.constructionUnit = ''
  form.supervisionUnit = ''
  form.builderUnit = ''
  form.startDate = ''
  form.plannedEndDate = ''
  form.actualEndDate = ''
  form.safeDays = 0
}

const populateForm = (row: any) => {
  form.id = row.id ?? null
  form.deptId = row.deptId || undefined
  form.managerId = row.managerId || undefined
  form.name = row.name || ''
  form.shortName = row.shortName || ''
  form.code = row.code || ''
  form.location = row.location || ''
  form.customerName = row.customerName || ''
  form.projectType = row.projectType || 'GENERAL'
  form.region = row.region || ''
  form.status = row.status || 'PLAN'
  form.stage = row.stage || 'PLAN'
  form.progressPercent = Number(row.progressPercent || 0)
  form.riskLevel = row.riskLevel || 'LOW'
  form.overview = row.overview || ''
  form.contractAmount = Number(row.contractAmount || 0)
  form.constructionUnit = row.constructionUnit || ''
  form.supervisionUnit = row.supervisionUnit || ''
  form.builderUnit = row.builderUnit || ''
  form.startDate = row.startDate || ''
  form.plannedEndDate = row.plannedEndDate || ''
  form.actualEndDate = row.actualEndDate || ''
  form.safeDays = Number(row.safeDays || 0)
}

const cleanParams = (source: Record<string, unknown>) =>
  Object.fromEntries(Object.entries(source).filter(([, value]) => value !== '' && value !== undefined && value !== null))

const loadLookup = async () => {
  const res = await request.get('/api/projects/lookup')
  const data = res?.data?.data || {}
  lookup.depts = normalizeDeptTree(data.depts || [])
  lookup.users = data.users || []
  lookup.statuses = data.statuses || []
  lookup.stages = data.stages || []
  lookup.riskLevels = data.riskLevels || []
  lookup.projectTypes = data.projectTypes || []
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/projects', { params: cleanParams(filters) })
    const data = res?.data?.data || {}
    list.value = data.list || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

const openCreate = async () => {
  resetForm()
  dialogVisible.value = true
}

const openEdit = async (row: ProjectRow) => {
  const res = await request.get(`/api/projects/${row.id}/detail`)
  populateForm(res?.data?.data?.detail || {})
  dialogVisible.value = true
}

const openDetail = (row: ProjectRow) => {
  router.push(`/system/projects/${row.id}`)
}

const ensureSuccess = (res: any, fallbackMessage: string) => {
  if (res?.data?.code === 200) {
    return true
  }
  ElMessage.error(res?.data?.msg || fallbackMessage)
  return false
}

const submitForm = async () => {
  const valid = await validateElForm(formRef.value, '请完善项目信息后再保存')
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const payload = {
      deptId: form.deptId,
      managerId: form.managerId,
      name: form.name,
      shortName: form.shortName || undefined,
      code: form.code,
      location: form.location || undefined,
      customerName: form.customerName || undefined,
      projectType: form.projectType,
      region: form.region || undefined,
      status: form.status,
      stage: form.stage,
      progressPercent: Number(form.progressPercent || 0),
      riskLevel: form.riskLevel,
      overview: form.overview || undefined,
      contractAmount: Number(form.contractAmount || 0),
      constructionUnit: form.constructionUnit || undefined,
      supervisionUnit: form.supervisionUnit || undefined,
      builderUnit: form.builderUnit || undefined,
      startDate: form.startDate || undefined,
      plannedEndDate: form.plannedEndDate || undefined,
      actualEndDate: form.actualEndDate || undefined,
      safeDays: Number(form.safeDays || 0)
    }

    if (form.id) {
      const res = await request.put(`/api/projects/${form.id}`, payload)
      if (!ensureSuccess(res, '项目更新失败')) {
        return
      }
      ElMessage.success('项目已更新')
    } else {
      const res = await request.post('/api/projects', payload)
      if (!ensureSuccess(res, '项目创建失败')) {
        return
      }
      ElMessage.success('项目已创建')
    }

    dialogVisible.value = false
    await loadList()
  } finally {
    saving.value = false
  }
}

const removeProject = async (row: ProjectRow) => {
  await ElMessageBox.confirm(`确认删除项目“${row.name}”吗？`, '删除项目', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  const res = await request.delete(`/api/projects/${row.id}`)
  if (!ensureSuccess(res, '项目删除失败')) {
    return
  }
  ElMessage.success('项目已删除')
  await loadList()
}

const resetFilters = async () => {
  filters.keyword = ''
  filters.name = ''
  filters.code = ''
  filters.stage = ''
  filters.projectType = ''
  filters.customerName = ''
  filters.manager = ''
  filters.member = ''
  await loadList()
}

const optionLabel = (options: OptionItem[], value: string) =>
  options.find(item => item.value === value)?.label || value || '-'

const formatDateTime = (value?: string) => {
  if (!value) {
    return '-'
  }
  return value.replace('T', ' ').slice(0, 16)
}

const statusTagType = (status: string) => {
  if (status === 'COMPLETED') {
    return 'success'
  }
  if (status === 'PAUSED') {
    return 'warning'
  }
  if (status === 'PLAN') {
    return 'info'
  }
  return 'primary'
}

const progressColor = (value: number) => {
  if (value >= 90) {
    return '#1f8f55'
  }
  if (value >= 60) {
    return '#d1891b'
  }
  return '#2f6bff'
}

onMounted(async () => {
  await loadLookup()
  await loadList()
})
</script>

<style scoped>
.project-list-page {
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
    radial-gradient(circle at top left, rgba(47, 107, 255, 0.18), transparent 32%),
    linear-gradient(135deg, #f9fbff, #eef4ff 48%, #f7f9fc 100%);
  border: 1px solid #dbe6ff;
}

.hero-copy {
  max-width: 760px;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #5f7bb2;
}

.hero-copy h1 {
  margin: 0;
  font-size: 30px;
  color: #182848;
}

.hero-copy p:last-child {
  margin: 10px 0 0;
  color: #5b6475;
  line-height: 1.7;
}

.hero-actions {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.summary-card {
  padding: 18px 20px;
  border-radius: 20px;
  background: #fff;
  border: 1px solid #e7edf6;
  box-shadow: 0 12px 30px rgba(17, 38, 79, 0.04);
}

.summary-card span,
.summary-card small {
  display: block;
  color: #6b7280;
}

.summary-card strong {
  display: block;
  margin: 10px 0 8px;
  font-size: 28px;
  color: #152033;
}

.filter-card,
.table-card {
  border-radius: 22px;
  border: 1px solid #e7edf6;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.card-head h3 {
  margin: 0;
  font-size: 18px;
  color: #182848;
}

.card-head p {
  margin: 6px 0 0;
  color: #7b8496;
}

.filter-form {
  margin-top: 4px;
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 4px 18px;
}

.filter-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.project-table :deep(.el-table__cell) {
  padding: 14px 0;
}

.name-link {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 0;
  border: 0;
  background: transparent;
  text-align: left;
  color: inherit;
  cursor: pointer;
}

.name-link strong {
  color: #1d3c78;
}

.name-link span,
.member-text {
  color: #7b8496;
}

.progress-cell {
  display: grid;
  grid-template-columns: 44px 1fr;
  align-items: center;
  gap: 10px;
}

.project-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0 16px;
}

.wide {
  grid-column: 1 / -1;
}

@media (max-width: 1280px) {
  .summary-grid,
  .filter-grid,
  .form-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .page-hero {
    flex-direction: column;
  }

  .hero-actions,
  .filter-actions {
    justify-content: flex-start;
  }

  .summary-grid,
  .filter-grid,
  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
