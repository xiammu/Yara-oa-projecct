<template>
  <div class="setting-page">
    <section class="setting-hero">
      <div>
        <p class="hero-kicker">Tenant Security</p>
        <h1>安全治理</h1>
        <p>查看当前租户的最小权限、越权防护、三员分立、审计开关与密码/国密模式配置。</p>
      </div>
      <div class="hero-meta">
        <span>当前租户：{{ currentTenantId }}</span>
        <span>当前页面：安全治理</span>
      </div>
    </section>

    <el-card shadow="never" class="security-card">
      <template #header>
        <div class="card-head">
          <div>
            <h3>治理能力概览</h3>
            <p>展示当前租户已启用的安全治理能力与关键运行模式。</p>
          </div>
          <el-button :loading="loading" @click="loadSecurityProfile">刷新</el-button>
        </div>
      </template>

      <div class="security-grid">
        <article class="security-item">
          <strong>审批中心</strong>
          <span>{{ securityProfile.approvalCenterEnabled ? '已启用' : '已停用' }}</span>
        </article>
        <article class="security-item">
          <strong>项目管理</strong>
          <span>{{ securityProfile.projectEnabled ? '已启用' : '已停用' }}</span>
        </article>
        <article class="security-item">
          <strong>日志审计</strong>
          <span>{{ securityProfile.operationAuditEnabled ? '已启用' : '已停用' }}</span>
        </article>
        <article class="security-item">
          <strong>三员分立</strong>
          <span>{{ securityProfile.threeMemberSeparationEnabled ? '已启用' : '已停用' }}</span>
        </article>
        <article class="security-item">
          <strong>越权防护</strong>
          <span>{{ securityProfile.privilegeGuardEnabled ? '已启用' : '已停用' }}</span>
        </article>
        <article class="security-item">
          <strong>密码/国密模式</strong>
          <span>{{ securityProfile.cryptoMode === 'GM' ? '国密预留模式' : '标准模式' }}</span>
        </article>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import request from '@/utils/request'
import { currentTenantLabel } from '@/utils/auth'

const loading = ref(false)
const currentTenantId = computed(() => currentTenantLabel())
const securityProfile = reactive<Record<string, any>>({
  approvalCenterEnabled: false,
  projectEnabled: false,
  operationAuditEnabled: false,
  threeMemberSeparationEnabled: false,
  privilegeGuardEnabled: false,
  cryptoMode: 'STANDARD'
})

const applySecurityProfile = (value: Record<string, any>) => {
  securityProfile.approvalCenterEnabled = value.approvalCenterEnabled === true
  securityProfile.projectEnabled = value.projectEnabled === true
  securityProfile.operationAuditEnabled = value.operationAuditEnabled === true
  securityProfile.threeMemberSeparationEnabled = value.threeMemberSeparationEnabled === true
  securityProfile.privilegeGuardEnabled = value.privilegeGuardEnabled === true
  securityProfile.cryptoMode = value.cryptoMode || 'STANDARD'
  localStorage.setItem('securityProfile', JSON.stringify({ ...securityProfile }))
}

const loadSecurityProfile = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/system/session')
    const data = res?.data?.data || {}
    applySecurityProfile(data.securityProfile && typeof data.securityProfile === 'object' ? data.securityProfile : {})
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadSecurityProfile()
})
</script>

<style scoped>
.setting-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.setting-hero {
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

.setting-hero h1 {
  margin: 0;
  font-size: 30px;
  color: #182848;
}

.setting-hero p:last-child {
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

.security-card {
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

.security-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.security-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 16px;
  border-radius: 16px;
  background: linear-gradient(180deg, #fbfdff, #f5f8ff);
  border: 1px solid #e1e9fb;
}

.security-item strong {
  color: #182848;
}

.security-item span {
  color: #6b7788;
}

@media (max-width: 768px) {
  .setting-hero,
  .card-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .security-grid {
    grid-template-columns: 1fr;
  }
}
</style>
