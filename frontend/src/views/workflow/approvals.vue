<template>
  <div class="approvals-page">
    <section class="page-hero">
      <div class="hero-copy">
        <p class="hero-kicker">Approval Center</p>
        <h1>通用审批中心</h1>
        <p>发起审批前即可预览完整流转路径，审批单会在提交时固化表单结构、流程节点、条件路线和抄送配置。</p>
      </div>
      <div class="hero-actions">
        <el-button v-if="canManageApprovalConfig" @click="openConfigPage">审批配置</el-button>
        <el-button @click="loadAll">刷新</el-button>
      </div>
    </section>

    <section class="summary-grid">
      <article v-for="item in summaryCards" :key="item.label" class="summary-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.tip }}</small>
      </article>
    </section>

    <section class="catalog-section">
      <div class="section-head">
        <div>
          <h3>可发起审批</h3>
          <p>按租户配置后的审批模板展示，支持发起前先预览节点路线。</p>
        </div>
      </div>
      <section class="catalog-grid">
        <article v-for="item in catalog" :key="item.id" class="approval-card">
          <div class="approval-head">
            <div>
              <p>{{ bizTypeLabel(item.bizType) }}</p>
              <h3>{{ item.name }}</h3>
            </div>
            <el-tag round>{{ item.form?.renderMode || 'FORM' }}</el-tag>
          </div>
          <p class="approval-desc">{{ item.description || '标准化审批模板，可直接提交。' }}</p>
          <div class="approval-meta">
            <span>{{ item.form?.fields?.length || 0 }} 个字段</span>
            <span>{{ (item.process?.nodes || []).length || 0 }} 个节点</span>
          </div>
          <div class="approval-foot">
            <el-button type="primary" @click="openLaunch(item)">发起审批</el-button>
          </div>
        </article>
      </section>
    </section>

    <el-card shadow="never" class="records-card">
      <template #header>
        <div class="section-head">
          <div>
            <h3>审批工作台</h3>
            <p>把待办、我发起的和抄送消息统一收敛到页签里，便于切换查看。</p>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab" class="record-tabs">
        <el-tab-pane label="待我处理" name="todo">
          <el-empty
            v-if="!canViewTasks"
            description="当前角色未开放任务查看权限"
            :image-size="80"
          />
          <el-table v-else v-loading="loading.tasks" :data="tasks" border>
            <el-table-column prop="serialNo" label="流程编号" min-width="150" />
            <el-table-column prop="title" label="标题" min-width="220" />
            <el-table-column prop="nodeName" label="当前节点" min-width="140" />
            <el-table-column prop="createTime" label="创建时间" min-width="170">
              <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button link type="primary" @click="openApprovalDetail(row.instanceId)">去处理</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="我发起的" name="started">
          <el-empty
            v-if="!canViewInstances"
            description="当前角色未开放审批实例查看权限"
            :image-size="80"
          />
          <el-table v-else v-loading="loading.instances" :data="instances" border>
            <el-table-column prop="serialNo" label="流程编号" min-width="150" />
            <el-table-column prop="title" label="标题" min-width="220" />
            <el-table-column label="类型" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="row.sourceType === 'RECORD' ? 'success' : 'warning'">
                  {{ row.sourceType === 'RECORD' ? '直接提交' : '审批流程' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="currentNodeName" label="当前节点" min-width="120" />
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column prop="startTime" label="发起时间" min-width="170">
              <template #default="{ row }">{{ formatDateTime(row.startTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button
                  v-if="row.sourceType !== 'RECORD'"
                  link
                  type="primary"
                  @click="openApprovalDetail(row.id)"
                >
                  查看详情
                </el-button>
                <el-tag v-else size="small" type="success">已入库</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="抄送我的" name="cc">
          <el-empty
            v-if="!canViewInstances"
            description="当前角色未开放审批实例查看权限"
            :image-size="80"
          />
          <el-table v-else v-loading="loading.cc" :data="ccList" border>
            <el-table-column prop="serialNo" label="流程编号" min-width="150" />
            <el-table-column prop="title" label="标题" min-width="220" />
            <el-table-column prop="nodeName" label="抄送节点" min-width="140" />
            <el-table-column prop="currentNodeName" label="当前状态节点" min-width="140" />
            <el-table-column prop="notifiedTime" label="通知时间" min-width="170">
              <template #default="{ row }">{{ formatDateTime(row.notifiedTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button link type="primary" @click="openApprovalDetail(row.instanceId)">查看详情</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-drawer v-model="drawerVisible" title="发起审批" size="760px">
      <div v-if="currentApproval" class="drawer-body">
        <section class="launch-head">
          <div>
            <p>{{ bizTypeLabel(currentApproval.bizType) }}</p>
            <h3>{{ currentApproval.name }}</h3>
          </div>
          <div class="launch-meta">
            <span>{{ currentLaunchForm?.name }}</span>
            <el-select
              v-if="(currentApproval.forms || []).length > 1"
              v-model="selectedLaunchFormId"
              class="launch-form-select"
              placeholder="请选择表单"
            >
              <el-option
                v-for="item in currentApproval.forms || []"
                :key="item.id"
                :label="`${item.name}（ID:${item.id}）`"
                :value="item.id"
              />
            </el-select>
            <el-radio-group
              v-if="currentLaunchForm?.renderMode === 'FORM_TABLE'"
              v-model="launchViewMode"
              size="small"
            >
              <el-radio-button value="form">表单</el-radio-button>
              <el-radio-button value="table">表格</el-radio-button>
            </el-radio-group>
          </div>
        </section>

        <el-input v-model="launchTitle" placeholder="请输入审批标题，留空则默认流程名称" />

        <DynamicFormRenderer
          v-model="launchData"
          :fields="currentLaunchForm?.fields || []"
          :mode="launchViewMode"
          :layout="currentLaunchForm?.tableLayout || []"
          :users="lookup.users"
          :depts="lookup.depts"
          :field-access-map="currentFieldAccessMap"
          :disabled="!currentCanEdit"
        />

        <section class="preview-card">
          <div class="section-head">
            <div>
              <h4>流程预览</h4>
              <p>根据当前表单值实时计算条件分支、审批节点和抄送对象。</p>
            </div>
            <el-button :loading="previewLoading" @click="loadPreview">刷新预览</el-button>
          </div>

          <el-empty v-if="!previewSteps.length && !previewLoading" description="填写表单后可查看完整流转路径" :image-size="72" />

          <div v-else class="preview-list">
            <article v-for="(step, index) in previewSteps" :key="`${step.nodeKey}-${index}`" class="preview-item">
              <div class="preview-index">{{ index + 1 }}</div>
              <div class="preview-main">
                <div class="preview-title">
                  <strong>{{ step.nodeName }}</strong>
                  <el-tag size="small" :type="step.nodeType === 'APPROVAL' ? 'warning' : step.nodeType === 'CONDITION' ? 'info' : 'success'">
                    {{ stepLabel(step.nodeType) }}
                  </el-tag>
                </div>
                <p>{{ step.summary || '-' }}</p>
                <div v-if="step.approvalModeLabel" class="preview-extra">
                  审批方式：{{ step.approvalModeLabel }}
                </div>
                <div v-if="step.branchName" class="preview-extra">
                  命中分支：{{ step.branchName }}
                </div>
                <div v-if="step.ccTargets?.length" class="preview-extra">
                  抄送：{{ step.ccTargets.join('、') }}
                </div>
              </div>
            </article>
          </div>
        </section>

        <div class="drawer-actions">
          <el-button @click="drawerVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" :disabled="!currentCanSubmit" @click="submitApproval">
            {{ currentCanSubmit ? '提交审批' : '当前无提交权限' }}
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { hasAnyPerm, hasPerm } from '@/utils/auth'
import DynamicFormRenderer from '@/components/workflow/DynamicFormRenderer.vue'
import { ensureDynamicFormValid } from '@/utils/dynamicForm'

const router = useRouter()
const drawerVisible = ref(false)
const submitting = ref(false)
const previewLoading = ref(false)
const currentApproval = ref<any>(null)
const selectedLaunchFormId = ref<number | null>(null)
const launchTitle = ref('')
const launchData = ref<Record<string, any>>({})
const previewSteps = ref<any[]>([])
const launchViewMode = ref<'form' | 'table'>('form')
const canManageApprovalConfig = hasAnyPerm(['workflow:update', 'workflow:manage'])
const canViewTasks = hasPerm('workflow:task:view')
const canViewInstances = hasPerm('workflow:instance:view')
const activeTab = ref(canViewTasks ? 'todo' : 'started')
let previewTimer: ReturnType<typeof setTimeout> | null = null

const loading = reactive({
  catalog: false,
  tasks: false,
  instances: false,
  cc: false,
  lookup: false
})

const lookup = reactive({
  users: [] as any[],
  depts: [] as any[]
})

const catalog = ref<any[]>([])
const tasks = ref<any[]>([])
const instances = ref<any[]>([])
const ccList = ref<any[]>([])

const summaryCards = computed(() => [
  { label: '审批模板', value: catalog.value.length, tip: '系统内置通用审批' },
  { label: '待我处理', value: canViewTasks ? tasks.value.length : '-', tip: '需当前用户处理' },
  { label: '我发起的', value: canViewInstances ? instances.value.length : '-', tip: '含审批流和直提单据' },
  { label: '抄送我的', value: canViewInstances ? ccList.value.length : '-', tip: '流程抄送消息汇总' }
])

const currentLaunchForm = computed(() => {
  if (!currentApproval.value) {
    return null
  }
  const forms = currentApproval.value.forms || []
  return forms.find((item: any) => item.id === selectedLaunchFormId.value) || forms[0] || currentApproval.value.form || null
})

const currentLaunchProcess = computed(() => currentLaunchForm.value?.process || currentApproval.value?.process || null)
const currentFieldAccessMap = computed(() => currentLaunchForm.value?.fieldAccessMap || {})
const currentCanSubmit = computed(() => currentApproval.value?.canSubmit !== false)
const currentCanEdit = computed(() => currentApproval.value?.canEdit !== false)

const loadLookup = async () => {
  loading.lookup = true
  try {
    const res = await request.get('/api/forms/lookup')
    const data = res?.data?.data || {}
    lookup.users = data.users || []
    lookup.depts = data.depts || []
  } finally {
    loading.lookup = false
  }
}

const loadCatalog = async () => {
  loading.catalog = true
  try {
    const res = await request.get('/api/approvals/catalog')
    catalog.value = res?.data?.data?.list || []
  } finally {
    loading.catalog = false
  }
}

const loadTasks = async () => {
  if (!canViewTasks) {
    tasks.value = []
    return
  }
  loading.tasks = true
  try {
    const res = await request.get('/api/workflow/tasks', { params: { tab: 'TODO' } })
    tasks.value = res?.data?.data?.list || []
  } finally {
    loading.tasks = false
  }
}

const loadInstances = async () => {
  if (!canViewInstances) {
    instances.value = []
    return
  }
  loading.instances = true
  try {
    const res = await request.get('/api/workflow/instances')
    instances.value = res?.data?.data?.list || []
  } finally {
    loading.instances = false
  }
}

const loadCcList = async () => {
  if (!canViewInstances) {
    ccList.value = []
    return
  }
  loading.cc = true
  try {
    const res = await request.get('/api/workflow/cc', {
      validateStatus: (status) => status === 200 || status === 404
    })
    if (res.status === 404) {
      ccList.value = []
      return
    }
    ccList.value = res?.data?.data?.list || []
  } finally {
    loading.cc = false
  }
}

const loadAll = async () => {
  await Promise.all([
    loadLookup(),
    loadCatalog(),
    loadTasks(),
    loadInstances(),
    loadCcList()
  ])
}

const openConfigPage = () => {
  router.push('/system/approvals/config')
}

const openLaunch = async (item: any) => {
  currentApproval.value = item
  selectedLaunchFormId.value = item?.forms?.[0]?.id || item?.form?.id || null
  launchTitle.value = ''
  launchData.value = {}
  previewSteps.value = []
  launchViewMode.value = item?.forms?.[0]?.renderMode === 'TABLE' || item?.form?.renderMode === 'TABLE' ? 'table' : 'form'
  drawerVisible.value = true
  await loadPreview()
}

const loadPreview = async () => {
  if (!currentLaunchProcess.value?.id) {
    previewSteps.value = []
    return
  }
  previewLoading.value = true
  try {
    const res = await request.post(`/api/processes/${currentLaunchProcess.value.id}/preview`, {
      data: { ...launchData.value }
    })
    previewSteps.value = res?.data?.data?.preview || []
  } finally {
    previewLoading.value = false
  }
}

const submitApproval = async () => {
  if (!currentLaunchProcess.value?.id || !currentCanSubmit.value) {
    return
  }
  const valid = ensureDynamicFormValid(
    currentLaunchForm.value?.fields || [],
    launchData.value,
    launchViewMode.value
  )
  if (!valid) {
    return
  }
  submitting.value = true
  try {
    const res = await request.post(`/api/processes/${currentLaunchProcess.value.id}/start`, {
      title: launchTitle.value.trim() || undefined,
      data: { ...launchData.value }
    })
    if (res?.data?.code === 200) {
      ElMessage.success('审批已发起')
      drawerVisible.value = false
      await Promise.all([loadTasks(), loadInstances(), loadCcList()])
      return
    }
    ElMessage.error(res?.data?.msg || '发起失败')
  } finally {
    submitting.value = false
  }
}

const openApprovalDetail = (id?: number) => {
  if (!id) {
    return
  }
  router.push(`/system/approvals/instances/${id}`)
}

const stepLabel = (type: string) => {
  if (type === 'START') {
    return '发起'
  }
  if (type === 'APPROVAL') {
    return '审批'
  }
  if (type === 'CONDITION') {
    return '条件'
  }
  if (type === 'END') {
    return '结束'
  }
  return type || '节点'
}

const bizTypeLabel = (value: string) => {
  if (value === 'LEAVE') {
    return '请假审批'
  }
  if (value === 'OVERTIME') {
    return '加班审批'
  }
  if (value === 'EXPENSE') {
    return '报销审批'
  }
  if (value === 'SAFETY_CHECK') {
    return '安全检查'
  }
  if (value === 'HAZARD_RECTIFY') {
    return '隐患整改'
  }
  if (value === 'MATERIAL_REVIEW') {
    return '材料报审'
  }
  if (value === 'HAZARD_CUSTOM') {
    return '隐患排查'
  }
  return value || '通用审批'
}

const formatDateTime = (value?: string) => (value ? value.replace('T', ' ').slice(0, 16) : '-')

watch(
  () => ({ ...launchData.value, processId: currentLaunchProcess.value?.id || 0, formId: selectedLaunchFormId.value || 0 }),
  () => {
    if (!drawerVisible.value) {
      return
    }
    if (previewTimer) {
      clearTimeout(previewTimer)
    }
    previewTimer = setTimeout(() => {
      loadPreview()
    }, 300)
  },
  { deep: true }
)

watch(currentLaunchForm, (form) => {
  if (!form) {
    return
  }
  launchViewMode.value = form.renderMode === 'TABLE' ? 'table' : 'form'
})

onMounted(async () => {
  await loadAll()
})
</script>

<style scoped>
.approvals-page {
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
  max-width: 760px;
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

.hero-copy h1 {
  font-size: 30px;
}

.hero-copy p:last-child,
.summary-card span,
.summary-card small,
.approval-desc,
.approval-meta,
.preview-main p,
.preview-extra,
.section-head p {
  color: #66758a;
}

.hero-actions,
.section-head,
.approval-head,
.approval-foot,
.launch-head,
.launch-meta,
.drawer-actions,
.preview-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.summary-grid,
.catalog-grid {
  display: grid;
  gap: 16px;
}

.summary-grid {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.catalog-grid {
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
}

.summary-card,
.approval-card,
.records-card,
.preview-card {
  border-radius: 20px;
}

.summary-card {
  padding: 20px 22px;
  background: #fff;
  border: 1px solid #e6ecfb;
  box-shadow: 0 12px 28px rgba(12, 38, 77, 0.05);
}

.summary-card strong {
  display: block;
  margin: 10px 0 6px;
  font-size: 26px;
  color: #17324d;
}

.catalog-section {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.approval-card {
  padding: 20px 22px;
  border: 1px solid #e3ebfb;
  background: linear-gradient(180deg, #ffffff, #f8fbff);
  box-shadow: 0 10px 24px rgba(23, 50, 77, 0.04);
}

.approval-head p,
.launch-head p {
  margin: 0 0 6px;
  color: #3565c6;
  font-size: 13px;
}

.approval-head h3,
.launch-head h3 {
  margin: 0;
  color: #17324d;
}

.approval-desc {
  min-height: 44px;
}

.approval-meta {
  display: flex;
  gap: 14px;
  font-size: 13px;
}

.record-tabs :deep(.el-tabs__header) {
  margin-bottom: 18px;
}

.drawer-body,
.preview-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.launch-form-select {
  width: 220px;
}

.preview-card {
  padding: 18px;
  border: 1px solid #e6ebf5;
  background: #f8fbff;
}

.preview-item {
  display: flex;
  gap: 14px;
  padding: 14px 16px;
  border-radius: 16px;
  background: #fff;
  border: 1px solid #e4eaf7;
}

.preview-index {
  width: 32px;
  height: 32px;
  flex: 0 0 32px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: #edf3ff;
  color: #2757b7;
  font-weight: 600;
}

.preview-main {
  flex: 1;
}

@media (max-width: 960px) {
  .page-hero,
  .hero-actions {
    flex-direction: column;
    align-items: flex-start;
  }

  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
