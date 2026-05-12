<template>
  <div v-if="visible && message" class="upgrade-prompt">
    <el-alert :title="message" type="warning" show-icon :closable="true" @close="visible = false">
      <template #default>
        <div class="upgrade-content">
          <span>当前租户套餐能力或有效期需要处理，可前往套餐中心完成升级、续费或查看订单。</span>
          <el-button type="warning" plain size="small" @click="router.push('/system/packages')">前往套餐中心</el-button>
        </div>
      </template>
    </el-alert>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import router from '@/router'

const visible = ref(false)
const message = ref('')

const syncFromStorage = () => {
  try {
    const tenantPackage = JSON.parse(localStorage.getItem('tenantPackage') || '{}')
    message.value = tenantPackage?.alertMessage || ''
    visible.value = Boolean(message.value)
  } catch {
    message.value = ''
    visible.value = false
  }
}

const handleAlert = (event: Event) => {
  const detail = (event as CustomEvent<{ message?: string }>).detail
  message.value = detail?.message || ''
  visible.value = Boolean(message.value)
}

onMounted(() => {
  syncFromStorage()
  window.addEventListener('tenant-package-alert', handleAlert)
  window.addEventListener('storage', syncFromStorage)
})

onUnmounted(() => {
  window.removeEventListener('tenant-package-alert', handleAlert)
  window.removeEventListener('storage', syncFromStorage)
})
</script>

<style scoped>
.upgrade-prompt {
  padding: 12px 20px 0;
  background: #f7f8fa;
}

.upgrade-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
</style>
