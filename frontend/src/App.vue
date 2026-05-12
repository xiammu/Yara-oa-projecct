<template>
  <div class="app-root">
    <div v-if="appError" class="app-error">
      <div class="app-error__card">
        <h1>页面加载失败</h1>
        <p>{{ appError }}</p>
        <div class="app-error__actions">
          <el-button type="primary" @click="reloadPage">重新加载</el-button>
          <el-button @click="goLogin">返回登录</el-button>
        </div>
      </div>
    </div>
    <router-view v-else :key="routerViewKey" />
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onErrorCaptured, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const router = useRouter()
const route = useRoute()
const appError = ref('')
const routerViewKey = ref(route.fullPath)

const formatError = (value: unknown) => {
  if (value instanceof Error) {
    return value.message || value.name
  }
  if (typeof value === 'string') {
    return value
  }
  return '请刷新页面后重试'
}

const handleGlobalError = (event: ErrorEvent) => {
  appError.value = formatError(event.error || event.message)
}

const handleUnhandledRejection = (event: PromiseRejectionEvent) => {
  appError.value = formatError(event.reason)
}

const reloadPage = () => {
  window.location.reload()
}

const goLogin = async () => {
  await router.push('/login')
  appError.value = ''
}

onMounted(() => {
  window.addEventListener('error', handleGlobalError)
  window.addEventListener('unhandledrejection', handleUnhandledRejection)
})

onBeforeUnmount(() => {
  window.removeEventListener('error', handleGlobalError)
  window.removeEventListener('unhandledrejection', handleUnhandledRejection)
})

watch(() => route.fullPath, (value) => {
  routerViewKey.value = value
  appError.value = ''
})

onErrorCaptured((error) => {
  appError.value = formatError(error)
  return false
})
</script>

<style>
html,
body,
#app {
  margin: 0;
  padding: 0;
  height: 100%;
}

.app-root {
  min-height: 100%;
}

.app-error {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: linear-gradient(135deg, #eef4fb 0%, #f8fbff 100%);
}

.app-error__card {
  width: min(560px, 100%);
  padding: 28px;
  border-radius: 20px;
  background: #fff;
  box-shadow: 0 20px 60px rgba(15, 23, 42, 0.12);
}

.app-error__card h1 {
  margin: 0 0 12px;
  font-size: 24px;
  color: #1f2937;
}

.app-error__card p {
  margin: 0;
  color: #6b7280;
  line-height: 1.7;
}

.app-error__actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
  flex-wrap: wrap;
}
</style>
