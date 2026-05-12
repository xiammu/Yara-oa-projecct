<template>
  <div class="dashboard">
    <el-card class="welcome" shadow="never">
      <h2>{{ welcomeTitle }}</h2>
      <p>{{ welcomeDesc }}</p>
      <div class="site-illustration" aria-hidden="true">
        <img v-if="illustrationUrl" :src="illustrationUrl" class="site-image" alt="" />
        <svg v-else viewBox="0 0 640 220" class="site-svg">
          <defs>
            <linearGradient id="skyGradient" x1="0" x2="0" y1="0" y2="1">
              <stop offset="0%" stop-color="#f2f8fd" />
              <stop offset="100%" stop-color="#dbe8f4" />
            </linearGradient>
          </defs>
          <rect x="0" y="0" width="640" height="220" rx="20" fill="url(#skyGradient)" />
          <ellipse cx="108" cy="54" rx="54" ry="18" fill="#ffffff" opacity="0.72" />
          <ellipse cx="460" cy="40" rx="48" ry="16" fill="#ffffff" opacity="0.68" />
          <rect x="0" y="176" width="640" height="44" rx="12" fill="#d7e3ef" />
          <rect x="0" y="188" width="640" height="32" fill="#c7d6e2" />
          <rect x="22" y="164" width="190" height="12" rx="6" fill="#f2b544" />
          <path d="M38 164h24l8-10h20l7 10h24" fill="none" stroke="#6f8fa6" stroke-width="5" stroke-linecap="round" />
          <circle cx="68" cy="176" r="8" fill="#465f73" />
          <circle cx="144" cy="176" r="8" fill="#465f73" />
          <rect x="36" y="90" width="150" height="86" rx="8" fill="#c98b40" />
          <rect x="48" y="76" width="128" height="18" rx="4" fill="#9b6832" />
          <rect x="56" y="112" width="32" height="64" fill="#fff1d6" />
          <rect x="98" y="112" width="32" height="64" fill="#fff1d6" />
          <rect x="140" y="112" width="26" height="64" fill="#fff1d6" />
          <rect x="206" y="44" width="136" height="132" rx="10" fill="#f2b544" />
          <rect x="220" y="30" width="108" height="18" rx="4" fill="#d59833" />
          <rect x="226" y="74" width="26" height="26" fill="#fff1d6" />
          <rect x="264" y="74" width="26" height="26" fill="#fff1d6" />
          <rect x="302" y="74" width="16" height="102" fill="#c98b40" />
          <rect x="224" y="116" width="26" height="26" fill="#fff1d6" />
          <rect x="262" y="116" width="26" height="26" fill="#fff1d6" />
          <rect x="386" y="82" width="124" height="94" rx="10" fill="#6f8fa6" />
          <rect x="398" y="68" width="96" height="14" rx="4" fill="#557287" />
          <rect x="408" y="108" width="24" height="24" fill="#dce9f2" />
          <rect x="442" y="108" width="24" height="24" fill="#dce9f2" />
          <rect x="476" y="108" width="24" height="24" fill="#dce9f2" />
          <rect x="530" y="24" width="10" height="152" fill="#465f73" />
          <rect x="540" y="24" width="76" height="10" fill="#465f73" />
          <line x1="580" y1="34" x2="516" y2="84" stroke="#465f73" stroke-width="6" />
          <line x1="556" y1="50" x2="556" y2="104" stroke="#465f73" stroke-width="4" />
          <circle cx="516" cy="90" r="10" fill="#465f73" />
          <rect x="494" y="90" width="44" height="8" rx="4" fill="#465f73" />
          <rect x="552" y="104" width="8" height="18" rx="4" fill="#f2b544" />
          <rect x="500" y="156" width="74" height="20" rx="6" fill="#f2b544" />
          <rect x="516" y="142" width="42" height="16" rx="4" fill="#8ea9bc" />
          <circle cx="518" cy="178" r="8" fill="#465f73" />
          <circle cx="552" cy="178" r="8" fill="#465f73" />
          <rect x="288" y="152" width="54" height="24" rx="4" fill="#fff1d6" />
          <rect x="84" y="58" width="12" height="18" rx="4" fill="#f2b544" />
          <rect x="98" y="60" width="28" height="14" rx="4" fill="#f2b544" />
        </svg>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import request from '@/utils/request'

const welcomeTitle = ref('欢迎进入智慧工地中台')
const welcomeDesc = ref('当前是最小可运行版本，已经接通登录、用户管理和项目入口，适合先联调基础链路。')
const illustrationUrl = ref('')

const loadWorkbenchConfig = async () => {
  try {
    const res = await request.get('/api/system/public-config')
    const data = res?.data?.data || {}
    welcomeTitle.value = data.workbenchWelcomeTitle || welcomeTitle.value
    welcomeDesc.value = data.workbenchWelcomeDesc || welcomeDesc.value
    illustrationUrl.value = data.workbenchIllustrationUrl || ''
  } catch {
    // keep defaults
  }
}

onMounted(() => {
  loadWorkbenchConfig()
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.welcome {
  order: -1;
}

.site-illustration {
  margin-top: 20px;
  padding-top: 8px;
}

.site-svg {
  display: block;
  width: 100%;
  max-width: 720px;
  margin: 0 auto;
  filter: drop-shadow(0 18px 26px rgba(67, 97, 126, 0.08));
}

.site-image {
  display: block;
  width: 100%;
  max-width: 720px;
  margin: 0 auto;
  object-fit: contain;
  filter: drop-shadow(0 18px 26px rgba(67, 97, 126, 0.08));
}

.welcome p {
  color: #606266;
  line-height: 1.7;
}
</style>
