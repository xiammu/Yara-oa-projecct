<template>
  <div class="audit-page">
    <section class="audit-hero">
      <div>
        <p class="hero-kicker">Operation Audit</p>
        <h1>操作审计</h1>
        <p>记录关键配置、权限与审批操作，满足等保审计留痕要求，便于单独检索与巡检。</p>
      </div>
      <div class="hero-meta">
        <span>当前租户：{{ currentTenantId }}</span>
        <span>当前页面：操作审计</span>
      </div>
    </section>

    <el-card shadow="never" class="audit-card">
      <template #header>
        <div class="card-head">
          <div>
            <h3>审计日志</h3>
            <p>保留关键系统配置、角色权限、菜单排序、审批动作的留痕记录。</p>
          </div>
          <el-button :loading="loading" @click="loadAuditLogs">刷新</el-button>
        </div>
      </template>

      <el-table v-loading="loading" :data="auditLogs" border stripe>
        <el-table-column prop="actionName" label="操作" min-width="140" />
        <el-table-column prop="moduleCode" label="模块" width="120" />
        <el-table-column prop="operatorName" label="操作人" min-width="120" />
        <el-table-column prop="requestPath" label="请求路径" min-width="240" />
        <el-table-column label="结果" width="100">
          <template #default="{ row }">
            <el-tag :type="row.success ? 'success' : 'danger'">{{ row.success ? '成功' : '失败' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="detail" label="说明" min-width="240" />
        <el-table-column prop="createTime" label="时间" min-width="170" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'

const currentTenantId = localStorage.getItem('tenantId') || ''
const loading = ref(false)
const auditLogs = ref<any[]>([])

const loadAuditLogs = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/system/audit/logs', {
      params: { page: 1, pageSize: 20 }
    })
    auditLogs.value = res?.data?.data?.list || []
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadAuditLogs()
})
</script>

<style scoped>
.audit-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.audit-hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 30px;
  border-radius: 24px;
  background:
    radial-gradient(circle at top left, rgba(20, 184, 166, 0.15), transparent 30%),
    linear-gradient(135deg, #f8fafc, #eef7f5 46%, #f4f7fb 100%);
  border: 1px solid #dcebe8;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: #66869e;
}

.audit-hero h1 {
  margin: 0;
  font-size: 30px;
  color: #182848;
}

.audit-hero p:last-child {
  margin: 10px 0 0;
  color: #5d6778;
  line-height: 1.7;
}

.hero-meta {
  display: flex;
  flex-direction: column;
  gap: 10px;
  color: #5f6d7f;
}

.audit-card {
  border-radius: 22px;
  border: 1px solid #e7edf6;
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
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

@media (max-width: 768px) {
  .audit-hero,
  .card-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
