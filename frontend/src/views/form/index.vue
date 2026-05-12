<template>
  <div class="form-page">
    <section class="page-hero">
      <div class="hero-copy">
        <p class="hero-kicker">Dynamic Form Studio</p>
        <h1>{{ pageTitle }}</h1>
        <p>{{ pageDesc }}</p>
      </div>
      <div class="hero-actions">
        <el-button @click="loadAll">刷新</el-button>
        <el-button v-if="hasPerm('form:create')" type="primary" @click="createNewForm">新建表单</el-button>
      </div>
    </section>

    <section class="summary-grid">
      <article v-for="item in summaryCards" :key="item.label" class="summary-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.tip }}</small>
      </article>
    </section>

    <el-card shadow="never" class="catalog-card">
      <template #header>
        <div class="card-head">
          <div>
            <h3>{{ sceneMode === 'hazard' ? '隐患排查表单目录' : '表单目录' }}</h3>
            <p>{{ sceneMode === 'hazard' ? '面向当前租户的巡查/巡检/隐患排查表单配置入口，完全复用现有设计器。' : '支持分类、管理员、可见成员管理，点击行或编辑按钮进入二级编辑页。' }}</p>
          </div>
        </div>
      </template>

      <el-table
        v-loading="loading"
        :data="visibleForms"
        row-key="id"
        height="100%"
        @row-click="handleRowClick"
      >
        <el-table-column prop="name" label="表单名称" min-width="180" />
        <el-table-column prop="code" label="表单编码" min-width="180" />
        <el-table-column prop="category" label="分类" min-width="120">
          <template #default="{ row }">{{ row.category || '-' }}</template>
        </el-table-column>
        <el-table-column label="审批模式" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="row.approvalEnabled ? 'warning' : 'success'">
              {{ row.approvalEnabled ? '需要审批' : '直接提交' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="processName" label="绑定流程" min-width="180">
          <template #default="{ row }">{{ row.approvalEnabled ? (row.processName || '未绑定') : '-' }}</template>
        </el-table-column>
        <el-table-column prop="managerName" label="管理员" min-width="140">
          <template #default="{ row }">{{ row.managerName || '-' }}</template>
        </el-table-column>
        <el-table-column label="可见成员" min-width="220">
          <template #default="{ row }">
            <span>{{ row.visibleMemberNames?.length ? row.visibleMemberNames.join('、') : '全员可见' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="fieldCount" label="字段数" width="90" />
        <el-table-column prop="processCount" label="流程数" width="90" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.enabled ? 'success' : 'info'">
              {{ row.enabled ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button v-if="hasPerm('form:update')" link type="primary" @click.stop="openEditor(row.id)">编辑</el-button>
            <el-button v-if="hasPerm('form:record:view')" link type="primary" @click.stop="openRecords(row)">记录</el-button>
            <el-button v-if="hasPerm('form:update')" link type="warning" @click.stop="toggleStatus(row)">
              {{ row.enabled ? '停用' : '启用' }}
            </el-button>
            <el-button v-if="hasPerm('form:delete')" link type="danger" @click.stop="removeForm(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="recordDialogVisible" title="表单提交记录" width="1040px">
      <el-table v-loading="recordLoading" :data="recordRows" border>
        <el-table-column prop="title" label="标题" min-width="180" />
        <el-table-column prop="status" label="状态" width="120" />
        <el-table-column prop="createdByName" label="提交人" width="120" />
        <el-table-column prop="createTime" label="提交时间" min-width="170" />
        <el-table-column
          v-for="field in recordFields"
          :key="field.fieldKey"
          :prop="field.fieldKey"
          :label="field.label"
          min-width="140"
        />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasPerm } from '@/utils/auth'

type FormSummary = {
  id: number
  name: string
  code: string
  bizType: string
  renderMode: string
  category: string
  approvalEnabled: boolean
  processId: number
  processName: string
  managerId: number
  managerName: string
  visibleMemberCount: number
  visibleMemberNames: string[]
  enabled: boolean
  fieldCount: number
  processCount: number
}

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const recordLoading = ref(false)
const recordDialogVisible = ref(false)
const forms = ref<FormSummary[]>([])
const recordFields = ref<any[]>([])
const recordRows = ref<any[]>([])

const SAFETY_BIZ_TYPES = ['SAFETY_CHECK', 'HAZARD_RECTIFY', 'MATERIAL_REVIEW', 'HAZARD_CUSTOM']
const sceneMode = computed(() => String(route.query.scene || ''))
const visibleForms = computed(() =>
  sceneMode.value === 'hazard'
    ? forms.value.filter(item => SAFETY_BIZ_TYPES.includes(item.bizType) || String(item.category || '').includes('安全') || String(item.category || '').includes('隐患'))
    : forms.value
)

const pageTitle = computed(() => (sceneMode.value === 'hazard' ? '隐患排查表单配置' : '动态表单配置'))
const pageDesc = computed(() =>
  sceneMode.value === 'hazard'
    ? '给每个租户开放独立的隐患排查表单配置入口，可自由创建、编辑、删除自己的巡查/巡检/隐患排查模板。'
    : '表单目录改为列表管理模式，表单新增与编辑统一进入二级页面，便于处理复杂字段设计、权限范围和流程联动配置。'
)

const summaryCards = computed(() => [
  { label: '表单总数', value: visibleForms.value.length, tip: sceneMode.value === 'hazard' ? '当前租户可见的安全表单' : '当前租户可见配置' },
  { label: '启用中', value: visibleForms.value.filter(item => item.enabled).length, tip: '可直接用于业务填报' },
  { label: '需审批', value: visibleForms.value.filter(item => item.approvalEnabled).length, tip: '提交后进入审批中心' },
  { label: '分类数', value: new Set(visibleForms.value.map(item => item.category).filter(Boolean)).size, tip: '支持目录化运营' }
])

const loadForms = async () => {
  const res = await request.get('/api/forms')
  forms.value = res?.data?.data?.list || []
}

const loadAll = async () => {
  loading.value = true
  try {
    await loadForms()
  } finally {
    loading.value = false
  }
}

const createNewForm = () => {
  if (sceneMode.value === 'hazard') {
    router.push('/system/forms/new?scene=hazard')
    return
  }
  router.push('/system/forms/new')
}

const openEditor = (id: number) => {
  const suffix = sceneMode.value === 'hazard' ? '?scene=hazard' : ''
  router.push(`/system/forms/${id}/edit${suffix}`)
}

const handleRowClick = (row: FormSummary) => {
  if (!hasPerm('form:update')) {
    return
  }
  openEditor(row.id)
}

const toggleStatus = async (row: FormSummary) => {
  const res = await request.put(`/api/forms/${row.id}/status`, { enabled: !row.enabled })
  if (res?.data?.code === 200) {
    ElMessage.success('状态已更新')
    await loadForms()
    return
  }
  ElMessage.error(res?.data?.msg || '更新失败')
}

const removeForm = async (row: FormSummary) => {
  await ElMessageBox.confirm(`确认删除表单“${row.name}”吗？`, '删除表单', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  const res = await request.delete(`/api/forms/${row.id}`)
  if (res?.data?.code === 200) {
    ElMessage.success('表单已删除')
    await loadForms()
    return
  }
  ElMessage.error(res?.data?.msg || '删除失败')
}

const openRecords = async (row: FormSummary) => {
  recordDialogVisible.value = true
  recordLoading.value = true
  try {
    const [detailRes, recordRes] = await Promise.all([
      request.get(`/api/forms/${row.id}`),
      request.get(`/api/forms/${row.id}/records`)
    ])
    recordFields.value = detailRes?.data?.data?.detail?.fields?.filter((field: any) => field.tableVisible !== false) || []
    recordRows.value = (recordRes?.data?.data?.list || []).map((item: any) => ({
      ...item,
      ...(item.data || {})
    }))
  } finally {
    recordLoading.value = false
  }
}

onMounted(() => {
  loadAll()
})

watch(
  () => route.query.scene,
  () => {
    loadAll()
  }
)
</script>

<style scoped>
.form-page {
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
    radial-gradient(circle at top left, rgba(38, 166, 154, 0.2), transparent 30%),
    linear-gradient(135deg, #f7fcfb, #eef9f6 48%, #f4f7fb 100%);
  border: 1px solid #cbe8df;
}

.hero-copy {
  max-width: 760px;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #1f8a7a;
}

.hero-copy h1 {
  margin: 0;
  font-size: 30px;
  color: #17324d;
}

.hero-copy p:last-child {
  color: #7a8699;
}

.hero-actions,
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.summary-card,
.catalog-card {
  border-radius: 22px;
}

.summary-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 20px 22px;
  background: linear-gradient(180deg, #ffffff, #f7fafc);
  border: 1px solid #e4edf4;
}

.summary-card span,
.card-head p {
  color: #7a8699;
}

.summary-card strong {
  font-size: 30px;
  color: #17324d;
}

.card-head {
  width: 100%;
}

.card-head h3 {
  margin: 0 0 6px;
  color: #17324d;
}

.card-head p {
  margin: 0;
}

@media (max-width: 1080px) {
  .page-hero,
  .card-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .summary-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
