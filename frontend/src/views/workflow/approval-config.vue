<template>
  <div class="approval-config-page">
    <section class="page-hero">
      <div class="hero-copy">
        <p class="hero-kicker">Approval Templates</p>
        <h1>审批中心模板配置</h1>
        <p>审批中心配置升级为模板列表与二级编辑页，支持业务模块、关联表单、可见与管理权限以及字段级权限统一维护。</p>
      </div>
      <div class="hero-actions">
        <el-button @click="goBack">返回审批中心</el-button>
        <el-button @click="loadData">刷新</el-button>
        <el-button v-if="canManageApprovalConfig" type="primary" @click="openCreate">新增模板</el-button>
      </div>
    </section>

    <section class="summary-grid">
      <article v-for="item in summaryCards" :key="item.label" class="summary-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.tip }}</small>
      </article>
    </section>

    <el-card shadow="never">
      <template #header>
        <div class="section-head">
          <div>
            <h3>模板列表</h3>
            <p>支持按名称、编码和业务模块筛选；若当前账号不在可见范围内，仅展示自己负责管理的模板。</p>
          </div>
        </div>
      </template>

      <el-empty
        v-if="!canManageApprovalConfig"
        description="当前角色未开放审批配置维护权限"
        :image-size="96"
      />

      <template v-else>
        <div class="filters">
          <el-input v-model="filters.keyword" clearable placeholder="搜索模板名称/编码" class="filter-item" @keyup.enter="loadList" />
          <el-select v-model="filters.moduleCode" clearable placeholder="关联业务模块" class="filter-item">
            <el-option v-for="item in modules" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-select v-model="filters.enabled" clearable placeholder="模板状态" class="filter-item">
            <el-option label="启用" :value="true" />
            <el-option label="停用" :value="false" />
          </el-select>
          <el-button type="primary" @click="loadList">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </div>

        <el-table v-loading="loading" :data="list" border>
          <el-table-column prop="name" label="模板名称" min-width="180" />
          <el-table-column prop="code" label="模板编码" min-width="160" />
          <el-table-column prop="moduleName" label="业务模块" min-width="120" />
          <el-table-column label="关联表单" min-width="240">
            <template #default="{ row }">
              <div class="tag-wrap">
                <el-tag v-for="item in row.formNames || []" :key="item" size="small" effect="plain">{{ item }}</el-tag>
                <span v-if="!(row.formNames || []).length" class="muted-text">未配置</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="visibleScope" label="可见权限" min-width="140" />
          <el-table-column prop="manageScope" label="管理权限" min-width="140" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="更新时间" min-width="170">
            <template #default="{ row }">{{ formatDateTime(row.updateTime || row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="220" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row.id)">编辑</el-button>
              <el-button link type="danger" @click="removeItem(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasAnyPerm } from '@/utils/auth'

const router = useRouter()
const canManageApprovalConfig = hasAnyPerm(['workflow:update', 'workflow:manage'])

const loading = ref(false)
const list = ref<any[]>([])
const modules = ref<Array<{ value: string; label: string }>>([])
const summary = reactive({
  total: 0,
  enabledCount: 0,
  disabledCount: 0
})

const filters = reactive({
  keyword: '',
  moduleCode: '',
  enabled: undefined as boolean | undefined
})

const summaryCards = computed(() => [
  { label: '模板总数', value: summary.total, tip: '当前账号可见的审批模板' },
  { label: '启用中', value: summary.enabledCount, tip: '可在审批中心直接发起' },
  { label: '已停用', value: summary.disabledCount, tip: '保留配置但不会在目录里展示' }
])

const loadLookup = async () => {
  if (!canManageApprovalConfig) {
    modules.value = []
    return
  }
  const res = await request.get('/api/approvals/config/lookup')
  modules.value = res?.data?.data?.modules || []
}

const loadList = async () => {
  if (!canManageApprovalConfig) {
    list.value = []
    return
  }
  loading.value = true
  try {
    const res = await request.get('/api/approvals/config', {
      params: {
        keyword: filters.keyword || undefined,
        moduleCode: filters.moduleCode || undefined,
        enabled: filters.enabled
      }
    })
    list.value = res?.data?.data?.list || []
    summary.total = Number(res?.data?.data?.summary?.total || 0)
    summary.enabledCount = Number(res?.data?.data?.summary?.enabledCount || 0)
    summary.disabledCount = Number(res?.data?.data?.summary?.disabledCount || 0)
  } finally {
    loading.value = false
  }
}

const loadData = async () => {
  await loadLookup()
  await loadList()
}

const resetFilters = async () => {
  filters.keyword = ''
  filters.moduleCode = ''
  filters.enabled = undefined
  await loadList()
}

const openCreate = () => {
  router.push('/system/approvals/config/new')
}

const openEdit = (id: number) => {
  router.push(`/system/approvals/config/${id}/edit`)
}

const removeItem = async (id: number) => {
  await ElMessageBox.confirm('删除后该审批模板将从审批中心配置中移除，确认继续吗？', '删除模板', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  const res = await request.delete(`/api/approvals/config/${id}`)
  if (res?.data?.code === 200) {
    ElMessage.success('模板已删除')
    await loadList()
    return
  }
  ElMessage.error(res?.data?.msg || '删除失败')
}

const goBack = () => {
  router.push('/system/approvals')
}

const formatDateTime = (value?: string) => (value ? value.replace('T', ' ').slice(0, 16) : '-')

onMounted(async () => {
  await loadData()
})
</script>

<style scoped>
.approval-config-page {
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
  max-width: 780px;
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
.section-head p,
.summary-card span,
.summary-card small,
.muted-text {
  color: #66758a;
}

.hero-actions,
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.summary-card {
  padding: 20px 22px;
  border-radius: 20px;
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

.filters {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.filter-item {
  width: 220px;
}

.tag-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

@media (max-width: 960px) {
  .page-hero,
  .hero-actions {
    flex-direction: column;
    align-items: flex-start;
  }

  .summary-grid {
    grid-template-columns: 1fr;
  }
}
</style>
