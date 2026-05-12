<template>
  <div class="approval-detail-page">
    <section class="page-hero">
      <div class="hero-copy">
        <p class="hero-kicker">Approval Detail</p>
        <h1>{{ detail?.title || '审批详情' }}</h1>
        <p>这里展示审批实例在发起当时固化下来的表单快照、流程快照、审批轨迹与抄送记录。</p>
      </div>
      <div class="hero-actions">
        <el-button @click="goBack">返回审批中心</el-button>
        <el-button @click="loadDetail">刷新</el-button>
      </div>
    </section>

    <el-skeleton v-if="loading && !detail" :rows="10" animated />

    <template v-else-if="detail">
      <section class="summary-grid">
        <article class="summary-card">
          <span>流程编号</span>
          <strong>{{ detail.serialNo || '-' }}</strong>
        </article>
        <article class="summary-card">
          <span>当前状态</span>
          <strong>{{ detail.status || '-' }}</strong>
        </article>
        <article class="summary-card">
          <span>当前节点</span>
          <strong>{{ detail.currentNodeName || '-' }}</strong>
        </article>
        <article class="summary-card">
          <span>发起人</span>
          <strong>{{ detail.starterName || '-' }}</strong>
        </article>
      </section>

      <el-card shadow="never" class="detail-card">
        <template #header>
          <div class="section-head">
            <div>
              <h3>表单快照</h3>
              <p>展示发起时复制下来的字段结构和提交数据。</p>
            </div>
          </div>
        </template>
        <DynamicFormRenderer
          :model-value="formData"
          :fields="formDetail.fields || []"
          :mode="formMode"
          :layout="formDetail.tableLayout || []"
          :users="lookup.users"
          :depts="lookup.depts"
          disabled
        />
      </el-card>

      <div class="detail-grid">
        <el-card shadow="never" class="detail-card">
          <template #header>
            <div class="section-head">
              <div>
                <h3>流程快照</h3>
                <p>按实例真实命中的条件路线回放流程。</p>
              </div>
            </div>
          </template>
          <div class="preview-list">
            <article
              v-for="(step, index) in detail.preview || []"
              :key="`${step.nodeKey}-${index}`"
              class="preview-item"
            >
              <div class="preview-index">{{ index + 1 }}</div>
              <div class="preview-main">
                <strong>{{ step.nodeName }}</strong>
                <p>{{ step.summary || '-' }}</p>
                <div v-if="step.branchName" class="preview-extra">命中分支：{{ step.branchName }}</div>
                <div v-if="step.ccTargets?.length" class="preview-extra">抄送：{{ step.ccTargets.join('、') }}</div>
              </div>
            </article>
          </div>
        </el-card>

        <el-card shadow="never" class="detail-card">
          <template #header>
            <div class="section-head">
              <div>
                <h3>审批轨迹</h3>
                <p>按节点执行顺序展示所有审批动作。</p>
              </div>
            </div>
          </template>
          <el-timeline>
            <el-timeline-item
              v-for="task in tasks"
              :key="task.id"
              :timestamp="formatDateTime(task.handledTime || task.createTime)"
            >
              <div class="task-line">
                <strong>{{ task.nodeName }}</strong>
                <span>{{ task.assigneeUserName || task.assigneeRoleName || '-' }} · {{ task.status }}</span>
                <p>{{ task.comment || '暂无审批意见' }}</p>
              </div>
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </div>

      <el-card shadow="never" class="detail-card">
        <template #header>
          <div class="section-head">
            <div>
              <h3>抄送记录</h3>
              <p>抄送通知不影响流转，仅保留快照记录。</p>
            </div>
          </div>
        </template>
        <el-empty v-if="!ccRecords.length" description="暂无抄送记录" :image-size="72" />
        <el-table v-else :data="ccRecords" border>
          <el-table-column prop="nodeName" label="所属节点" min-width="160" />
          <el-table-column prop="recipientUserName" label="接收人" min-width="120" />
          <el-table-column prop="sourceType" label="来源类型" width="100" />
          <el-table-column prop="sourceName" label="来源" min-width="140" />
          <el-table-column prop="status" label="状态" width="100" />
          <el-table-column prop="notifiedTime" label="通知时间" min-width="170">
            <template #default="{ row }">{{ formatDateTime(row.notifiedTime) }}</template>
          </el-table-column>
        </el-table>
      </el-card>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/request'
import DynamicFormRenderer from '@/components/workflow/DynamicFormRenderer.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const instanceDetail = ref<any>({})

const lookup = reactive({
  users: [] as any[],
  depts: [] as any[]
})

const detail = computed(() => instanceDetail.value?.detail || null)
const formDetail = computed(() => instanceDetail.value?.form || {})
const tasks = computed(() => instanceDetail.value?.tasks || [])
const ccRecords = computed(() => instanceDetail.value?.ccRecords || [])
const formData = computed(() => detail.value?.data || instanceDetail.value?.record?.data || {})
const formMode = computed<'form' | 'table'>(() => (formDetail.value?.renderMode === 'TABLE' ? 'table' : 'form'))

const loadLookup = async () => {
  const res = await request.get('/api/processes/lookup')
  const data = res?.data?.data || {}
  lookup.users = data.users || []
  lookup.depts = data.depts || []
}

const loadDetail = async () => {
  if (!route.params.id) {
    return
  }
  loading.value = true
  try {
    const res = await request.get(`/api/workflow/instances/${route.params.id}`)
    instanceDetail.value = res?.data?.data || {}
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.push('/system/approvals')
}

const formatDateTime = (value?: string) => (value ? value.replace('T', ' ').slice(0, 16) : '-')

onMounted(async () => {
  await Promise.all([loadLookup(), loadDetail()])
})

watch(
  () => route.params.id,
  async () => {
    await loadDetail()
  }
)
</script>

<style scoped>
.approval-detail-page {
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

.hero-copy p:last-child,
.section-head p,
.summary-card span,
.preview-main p,
.preview-extra,
.task-line p {
  color: #66758a;
}

.hero-actions,
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.summary-grid,
.detail-grid {
  display: grid;
  gap: 16px;
}

.summary-grid {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.detail-grid {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.summary-card,
.detail-card {
  border-radius: 22px;
  border: 1px solid #e4edf4;
  background: linear-gradient(180deg, #ffffff, #f7fafc);
}

.summary-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 20px 22px;
}

.summary-card strong {
  font-size: 26px;
  color: #17324d;
}

.preview-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.preview-item {
  display: flex;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid #e4edf4;
  border-radius: 18px;
  background: #fbfdff;
}

.preview-index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #e8f0ff;
  color: #3565c6;
  font-weight: 600;
}

.preview-main,
.task-line {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.task-line span {
  color: #17324d;
  font-size: 13px;
}

@media (max-width: 1200px) {
  .detail-grid,
  .summary-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 900px) {
  .page-hero,
  .hero-actions,
  .section-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
