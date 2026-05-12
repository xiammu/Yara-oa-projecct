<template>
  <div class="platform-config-page">
    <section class="platform-hero">
      <div>
        <p class="hero-kicker">Platform Parameters</p>
        <h1>平台参数配置</h1>
        <p>集中维护平台级公共参数，当前支持系统名称、工作台欢迎语、登录页文案与插画。</p>
      </div>
      <div class="hero-meta">
        <span>后端：http://127.0.0.1:8080</span>
        <span>前端：http://127.0.0.1:5173</span>
        <span>当前租户：{{ currentTenantId }}</span>
      </div>
    </section>

    <el-card shadow="never" class="config-card">
      <template #header>
        <div class="card-head">
          <div>
            <h3>平台参数</h3>
            <p>修改后，系统名称、工作台欢迎语、登录页文案与插画会立即同步更新。</p>
          </div>
          <el-button v-if="canEdit" type="primary" :loading="saving" @click="savePlatformConfig">保存参数</el-button>
        </div>
      </template>

      <el-skeleton v-if="loading" :rows="4" animated />

        <el-form v-else label-width="112px" class="platform-form">
          <el-form-item label="系统名称" required>
            <el-input v-model="platformConfig.systemName" :disabled="!canEdit" maxlength="64" placeholder="请输入全局系统名称" />
          </el-form-item>
          <el-form-item label="欢迎语标题" required>
            <el-input v-model="platformConfig.workbenchWelcomeTitle" :disabled="!canEdit" maxlength="64" placeholder="请输入工作台欢迎语标题" />
          </el-form-item>
          <el-form-item label="欢迎语描述" required>
            <el-input
              v-model="platformConfig.workbenchWelcomeDesc"
              :disabled="!canEdit"
              type="textarea"
              :rows="4"
              maxlength="255"
              placeholder="请输入工作台欢迎语描述"
            />
          </el-form-item>
          <el-form-item label="工作台插画">
            <el-input
              v-model="platformConfig.workbenchIllustrationUrl"
              :disabled="!canEdit"
              maxlength="255"
              placeholder="可填写图片 URL，留空则使用默认插画"
            />
          </el-form-item>
          <el-divider content-position="left">登录页配置</el-divider>
          <el-form-item label="登录页标题">
            <el-input v-model="platformConfig.loginPageSlogan" :disabled="!canEdit" maxlength="128" placeholder="请输入登录页主标题" />
          </el-form-item>
          <el-form-item label="登录页描述">
            <el-input v-model="platformConfig.loginPageDesc" :disabled="!canEdit" type="textarea" :rows="3" maxlength="255" placeholder="请输入登录页描述" />
          </el-form-item>
          <el-form-item label="右侧标题">
            <el-input v-model="platformConfig.loginFormTitle" :disabled="!canEdit" maxlength="128" placeholder="请输入右侧登录标题" />
          </el-form-item>
          <el-form-item label="登录提示">
            <el-input v-model="platformConfig.loginTip" :disabled="!canEdit" maxlength="128" placeholder="请输入登录提示" />
          </el-form-item>
          <el-form-item label="登录按钮">
            <el-input v-model="platformConfig.loginBtnText" :disabled="!canEdit" maxlength="32" placeholder="请输入按钮文案" />
          </el-form-item>
          <el-form-item label="短信标签">
            <el-input v-model="platformConfig.loginTabSms" :disabled="!canEdit" maxlength="32" placeholder="请输入短信登录标签" />
          </el-form-item>
          <el-form-item label="密码标签">
            <el-input v-model="platformConfig.loginTabPassword" :disabled="!canEdit" maxlength="32" placeholder="请输入账号密码登录标签" />
          </el-form-item>
          <el-form-item label="注册标签">
            <el-input v-model="platformConfig.loginTabRegister" :disabled="!canEdit" maxlength="32" placeholder="请输入注册加入标签" />
          </el-form-item>
          <el-form-item label="微信入口">
            <el-input v-model="platformConfig.loginWechatEntryText" :disabled="!canEdit" maxlength="64" placeholder="请输入微信入口文案" />
          </el-form-item>
          <el-form-item label="账号占位">
            <el-input v-model="platformConfig.loginAccountPlaceholder" :disabled="!canEdit" maxlength="64" placeholder="请输入账号输入框占位符" />
          </el-form-item>
          <el-form-item label="密码占位">
            <el-input v-model="platformConfig.loginPasswordPlaceholder" :disabled="!canEdit" maxlength="64" placeholder="请输入密码输入框占位符" />
          </el-form-item>
          <el-form-item label="验证码占位">
            <el-input v-model="platformConfig.loginCodePlaceholder" :disabled="!canEdit" maxlength="64" placeholder="请输入验证码输入框占位符" />
          </el-form-item>
          <el-form-item label="滑块文案">
            <el-input v-model="platformConfig.loginSlideTip" :disabled="!canEdit" maxlength="64" placeholder="请输入滑动验证提示" />
          </el-form-item>
          <el-form-item label="注册提示">
            <el-input v-model="platformConfig.loginRegisterTip" :disabled="!canEdit" type="textarea" :rows="2" maxlength="255" placeholder="请输入注册页提示" />
          </el-form-item>
        </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { hasPerm } from '@/utils/auth'

interface OptionItem {
  itemValue: string
  itemLabel: string
}

const currentTenantId = localStorage.getItem('tenantId') || ''
const loading = ref(false)
const saving = ref(false)
const canEdit = computed(() => hasPerm('setting:update'))
const platformConfig = ref({
  systemName: localStorage.getItem('systemName') || 'Yara ERP',
  workbenchWelcomeTitle: '欢迎进入智慧工地中台',
  workbenchWelcomeDesc: '当前是最小可运行版本，已经接通登录、用户管理和项目入口，适合先联调基础链路。',
  workbenchIllustrationUrl: '',
  loginPageSlogan: '多租户 SaaS 数字化管理平台',
  loginPageDesc: '支持短信验证码登录、账号密码登录与注册加入，登录后按企业独立隔离。',
  loginFormTitle: '登录 Yara OA+ERP',
  loginTip: '登录后可切换企业',
  loginBtnText: '登录',
  loginSlideTip: '拖动滑块完成安全验证',
  loginTabSms: '短信登录',
  loginTabPassword: '账号密码登录',
  loginTabRegister: '注册加入',
  loginWechatEntryText: '微信快捷登录',
  loginMobilePlaceholder: '请输入手机号',
  loginAccountPlaceholder: '请输入账号/手机号/邮箱',
  loginPasswordPlaceholder: '请输入密码',
  loginCodePlaceholder: '请输入短信验证码',
  loginRegisterTip: '未开放企业编码加入时，可联系管理员通过手机号邀请。'
})

const loadPlatformConfig = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/system/options')
    const groups = res?.data?.data?.groups || []
    const platformGroup = groups.find((group: any) => group?.typeCode === 'platform_config')
    const systemName = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'system_name')?.itemLabel
    const welcomeTitle = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'workbench_welcome_title')?.itemLabel
    const welcomeDesc = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'workbench_welcome_desc')?.itemLabel
    const illustrationUrl = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'workbench_illustration_url')?.itemLabel
    const loginPageSlogan = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_page_slogan')?.itemLabel
    const loginPageDesc = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_page_desc')?.itemLabel
    const loginFormTitle = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_form_title')?.itemLabel
    const loginTip = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_tip')?.itemLabel
    const loginBtnText = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_btn_text')?.itemLabel
    const loginSlideTip = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_slide_tip')?.itemLabel
    const loginTabSms = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_tab_sms')?.itemLabel
    const loginTabPassword = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_tab_password')?.itemLabel
    const loginTabRegister = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_tab_register')?.itemLabel
    const loginWechatEntryText = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_wechat_entry_text')?.itemLabel
    const loginMobilePlaceholder = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_mobile_placeholder')?.itemLabel
    const loginAccountPlaceholder = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_account_placeholder')?.itemLabel
    const loginPasswordPlaceholder = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_password_placeholder')?.itemLabel
    const loginCodePlaceholder = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_code_placeholder')?.itemLabel
    const loginRegisterTip = (platformGroup?.items || []).find((item: OptionItem) => item.itemValue === 'login_register_tip')?.itemLabel
    if (systemName) {
      platformConfig.value.systemName = systemName
      localStorage.setItem('systemName', systemName)
    }
    if (welcomeTitle) {
      platformConfig.value.workbenchWelcomeTitle = welcomeTitle
    }
    if (welcomeDesc) {
      platformConfig.value.workbenchWelcomeDesc = welcomeDesc
    }
    if (illustrationUrl !== undefined) {
      platformConfig.value.workbenchIllustrationUrl = illustrationUrl
    }
    if (loginPageSlogan) platformConfig.value.loginPageSlogan = loginPageSlogan
    if (loginPageDesc) platformConfig.value.loginPageDesc = loginPageDesc
    if (loginFormTitle) platformConfig.value.loginFormTitle = loginFormTitle
    if (loginTip) platformConfig.value.loginTip = loginTip
    if (loginBtnText) platformConfig.value.loginBtnText = loginBtnText
    if (loginSlideTip) platformConfig.value.loginSlideTip = loginSlideTip
    if (loginTabSms) platformConfig.value.loginTabSms = loginTabSms
    if (loginTabPassword) platformConfig.value.loginTabPassword = loginTabPassword
    if (loginTabRegister) platformConfig.value.loginTabRegister = loginTabRegister
    if (loginWechatEntryText) platformConfig.value.loginWechatEntryText = loginWechatEntryText
    if (loginMobilePlaceholder) platformConfig.value.loginMobilePlaceholder = loginMobilePlaceholder
    if (loginAccountPlaceholder) platformConfig.value.loginAccountPlaceholder = loginAccountPlaceholder
    if (loginPasswordPlaceholder) platformConfig.value.loginPasswordPlaceholder = loginPasswordPlaceholder
    if (loginCodePlaceholder) platformConfig.value.loginCodePlaceholder = loginCodePlaceholder
    if (loginRegisterTip) platformConfig.value.loginRegisterTip = loginRegisterTip
  } finally {
    loading.value = false
  }
}

const savePlatformConfig = async () => {
  const systemName = platformConfig.value.systemName.trim()
  if (!systemName) {
    ElMessage.error('请输入系统名称')
    return
  }
  saving.value = true
  try {
    const res = await request.put('/api/system/options/platform_config', {
      typeCode: 'platform_config',
      typeName: '平台参数',
      items: [
        {
          itemValue: 'system_name',
          itemLabel: systemName,
          sort: 1,
          enabled: true,
          remark: '全局系统名称'
        },
        {
          itemValue: 'workbench_welcome_title',
          itemLabel: platformConfig.value.workbenchWelcomeTitle.trim(),
          sort: 2,
          enabled: true,
          remark: '工作台欢迎语标题'
        },
        {
          itemValue: 'workbench_welcome_desc',
          itemLabel: platformConfig.value.workbenchWelcomeDesc.trim(),
          sort: 3,
          enabled: true,
          remark: '工作台欢迎语描述'
        },
        {
          itemValue: 'workbench_illustration_url',
          itemLabel: platformConfig.value.workbenchIllustrationUrl.trim(),
          sort: 4,
          enabled: true,
          remark: '工作台插画URL，留空则使用默认内置插画'
        },
        {
          itemValue: 'login_page_slogan',
          itemLabel: platformConfig.value.loginPageSlogan.trim(),
          sort: 10,
          enabled: true,
          remark: '登录页主标题'
        },
        {
          itemValue: 'login_page_desc',
          itemLabel: platformConfig.value.loginPageDesc.trim(),
          sort: 11,
          enabled: true,
          remark: '登录页副标题'
        },
        {
          itemValue: 'login_form_title',
          itemLabel: platformConfig.value.loginFormTitle.trim(),
          sort: 12,
          enabled: true,
          remark: '登录页右侧标题'
        },
        {
          itemValue: 'login_tip',
          itemLabel: platformConfig.value.loginTip.trim(),
          sort: 13,
          enabled: true,
          remark: '登录页提示文字'
        },
        {
          itemValue: 'login_btn_text',
          itemLabel: platformConfig.value.loginBtnText.trim(),
          sort: 14,
          enabled: true,
          remark: '登录按钮文字'
        },
        {
          itemValue: 'login_slide_tip',
          itemLabel: platformConfig.value.loginSlideTip.trim(),
          sort: 15,
          enabled: true,
          remark: '滑块验证文案'
        },
        {
          itemValue: 'login_tab_sms',
          itemLabel: platformConfig.value.loginTabSms.trim(),
          sort: 16,
          enabled: true,
          remark: '短信登录标签'
        },
        {
          itemValue: 'login_tab_password',
          itemLabel: platformConfig.value.loginTabPassword.trim(),
          sort: 17,
          enabled: true,
          remark: '账号密码登录标签'
        },
        {
          itemValue: 'login_tab_register',
          itemLabel: platformConfig.value.loginTabRegister.trim(),
          sort: 18,
          enabled: true,
          remark: '注册加入标签'
        },
        {
          itemValue: 'login_wechat_entry_text',
          itemLabel: platformConfig.value.loginWechatEntryText.trim(),
          sort: 19,
          enabled: true,
          remark: '微信入口文案'
        },
        {
          itemValue: 'login_mobile_placeholder',
          itemLabel: platformConfig.value.loginMobilePlaceholder.trim(),
          sort: 20,
          enabled: true,
          remark: '手机号输入框占位符'
        },
        {
          itemValue: 'login_account_placeholder',
          itemLabel: platformConfig.value.loginAccountPlaceholder.trim(),
          sort: 21,
          enabled: true,
          remark: '账号输入框占位符'
        },
        {
          itemValue: 'login_password_placeholder',
          itemLabel: platformConfig.value.loginPasswordPlaceholder.trim(),
          sort: 22,
          enabled: true,
          remark: '密码输入框占位符'
        },
        {
          itemValue: 'login_code_placeholder',
          itemLabel: platformConfig.value.loginCodePlaceholder.trim(),
          sort: 23,
          enabled: true,
          remark: '验证码输入框占位符'
        },
        {
          itemValue: 'login_register_tip',
          itemLabel: platformConfig.value.loginRegisterTip.trim(),
          sort: 24,
          enabled: true,
          remark: '注册页提示文字'
        }
      ]
    })
    if (res?.data?.code !== 200) {
      ElMessage.error(res?.data?.msg || '保存失败')
      return
    }
    localStorage.setItem('systemName', systemName)
    window.dispatchEvent(new CustomEvent('app-system-name-changed', {
      detail: { systemName }
    }))
    ElMessage.success('平台参数已保存')
    await loadPlatformConfig()
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadPlatformConfig()
})
</script>

<style scoped>
.platform-config-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.platform-hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 30px;
  border-radius: 24px;
  background:
    radial-gradient(circle at top left, rgba(59, 130, 246, 0.14), transparent 30%),
    linear-gradient(135deg, #f8fbff, #eff6ff 48%, #f5f8fc 100%);
  border: 1px solid #dbe7f5;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: #5d78a5;
}

.platform-hero h1 {
  margin: 0;
  font-size: 30px;
  color: #182848;
}

.platform-hero p:last-child {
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

.config-card {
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

.platform-form {
  max-width: 720px;
}

@media (max-width: 768px) {
  .platform-hero,
  .card-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
