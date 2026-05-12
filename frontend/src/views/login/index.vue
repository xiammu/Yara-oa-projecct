<template>
  <div class="login-wrap">
    <div class="login-shell">
      <section class="brand-panel">
        <div class="brand-copy">
          <span class="brand-chip">{{ config.systemName }}</span>
          <h1>{{ config.loginPageSlogan }}</h1>
          <p>{{ config.loginPageDesc }}</p>
        </div>
        <div class="brand-card-grid">
          <article class="brand-card">
            <h3>{{ config.brandFeature1Title }}</h3>
            <p>{{ config.brandFeature1Desc }}</p>
          </article>
          <article class="brand-card">
            <h3>{{ config.brandFeature2Title }}</h3>
            <p>{{ config.brandFeature2Desc }}</p>
          </article>
          <article class="brand-card">
            <h3>{{ config.brandFeature3Title }}</h3>
            <p>{{ config.brandFeature3Desc }}</p>
          </article>
        </div>
      </section>

      <section class="login-panel">
        <div class="login-panel-head">
          <h2>{{ config.loginFormTitle }}</h2>
          <p>{{ config.loginTip }}</p>
        </div>

        <el-tabs v-model="activeTab" class="login-tabs" stretch>
          <el-tab-pane :label="config.loginTabSms" name="sms">
            <el-form ref="smsFormRef" :model="smsForm" :rules="smsRules" label-width="0" class="auth-form">
              <el-form-item prop="mobile">
                <el-input v-model="smsForm.mobile" :placeholder="config.loginMobilePlaceholder" prefix-icon="Iphone" />
              </el-form-item>
              <el-form-item prop="code">
                <div class="code-row">
                  <el-input v-model="smsForm.code" :placeholder="config.loginCodePlaceholder" prefix-icon="ChatDotRound" />
                  <el-button :disabled="smsCountdown > 0" @click="sendCode('sms')">
                    {{ smsCountdown > 0 ? `${smsCountdown}s` : config.loginCodeButtonText }}
                  </el-button>
                </div>
              </el-form-item>
              <el-button type="primary" class="login-btn" @click="submitSmsLogin">{{ config.loginBtnText }}</el-button>
            </el-form>
          </el-tab-pane>

          <el-tab-pane :label="config.loginTabPassword" name="account">
            <el-form ref="accountFormRef" :model="accountForm" :rules="accountRules" label-width="0" class="auth-form">
              <el-form-item prop="identifier">
                <el-input v-model="accountForm.identifier" :placeholder="config.loginAccountPlaceholder" prefix-icon="User" />
              </el-form-item>
              <el-form-item prop="password">
                <el-input
                  v-model="accountForm.password"
                  type="password"
                  show-password
                  :placeholder="config.loginPasswordPlaceholder"
                  prefix-icon="Lock"
                />
              </el-form-item>
              <div class="slider-verify" :class="{ verified: sliderState.verified }">
                <div class="slider-verify-head">
                  <span>{{ sliderState.verified ? config.loginSlideVerifiedText : config.loginSlidePromptText }}</span>
                  <el-button link size="small" @click="resetSliderChallenge(false)">刷新</el-button>
                </div>
                <div class="slider-track" @click="onSliderTrackClick">
                  <div class="slider-fill" :style="{ width: `${sliderState.percent}%` }"></div>
                  <button
                    type="button"
                    class="slider-thumb"
                    aria-label="安全验证滑块"
                    :style="{ left: `${sliderState.percent}%` }"
                    @mousedown.prevent="onSliderDragStart"
                    @touchstart.prevent="onSliderDragStart"
                    @keydown="onSliderThumbKeydown"
                  >
                    <span>{{ sliderState.verified ? '✓' : '»' }}</span>
                  </button>
                  <div class="slider-label">{{ config.loginSlideHint }}</div>
                </div>
              </div>
              <el-button type="primary" class="login-btn" @click="submitAccountLogin">{{ config.loginBtnText }}</el-button>
            </el-form>
          </el-tab-pane>

          <el-tab-pane :label="config.loginTabRegister" name="register">
            <el-form ref="registerFormRef" :model="registerForm" :rules="registerRules" label-width="88px" class="auth-form register-form">
              <el-form-item label="手机号" prop="mobile">
                <el-input v-model="registerForm.mobile" :placeholder="config.loginMobilePlaceholder" />
              </el-form-item>
              <el-form-item label="验证码" prop="code">
                <div class="code-row">
                  <el-input v-model="registerForm.code" :placeholder="config.loginCodePlaceholder" />
                  <el-button :disabled="registerCountdown > 0" @click="sendCode('register')">
                    {{ registerCountdown > 0 ? `${registerCountdown}s` : config.loginCodeButtonText }}
                  </el-button>
                </div>
              </el-form-item>
              <el-form-item label="姓名" prop="realName">
                <el-input v-model="registerForm.realName" placeholder="请输入姓名" />
              </el-form-item>
              <el-form-item label="登录密码" prop="password">
                <el-input v-model="registerForm.password" type="password" show-password :placeholder="config.loginPasswordPlaceholder" />
              </el-form-item>
              <el-form-item label="加入方式" prop="mode">
                <el-radio-group v-model="registerForm.mode">
                  <el-radio-button label="CREATE">创建新企业</el-radio-button>
                  <el-radio-button label="JOIN">加入已有企业</el-radio-button>
                </el-radio-group>
              </el-form-item>
              <template v-if="registerForm.mode === 'CREATE'">
                <el-form-item label="企业名称" prop="tenantName">
                  <el-input v-model="registerForm.tenantName" placeholder="请输入企业名称" />
                </el-form-item>
                <el-form-item label="企业编码" prop="tenantCode">
                  <el-input v-model="registerForm.tenantCode" placeholder="可选，留空自动生成" />
                </el-form-item>
              </template>
              <template v-else>
                <el-form-item label="企业编码" prop="joinTenantCode">
                  <el-input v-model="registerForm.joinTenantCode" placeholder="输入企业编码可直接加入" />
                </el-form-item>
                <el-form-item label="邀请码" prop="inviteCode">
                  <el-input v-model="registerForm.inviteCode" placeholder="若管理员已邀请，可输入邀请码" />
                </el-form-item>
                <div class="register-tip">{{ config.loginRegisterTip }}</div>
              </template>
              <el-button type="primary" class="login-btn" @click="submitRegister">{{ config.loginBtnText }}</el-button>
            </el-form>
          </el-tab-pane>
        </el-tabs>

        <div class="wechat-entry">
          <el-button text type="primary" class="wechat-btn" @click="toastWechat">
            <el-icon><ChatDotRound /></el-icon>
            {{ config.loginWechatEntryText }}
          </el-button>
        </div>
      </section>
    </div>

    <el-dialog v-model="tenantDialog.visible" title="请选择登录企业" width="620px" class="tenant-dialog">
      <div class="tenant-dialog-tip">检测到当前身份关联多个企业，请选择本次要进入的企业。</div>
      <el-radio-group v-model="tenantDialog.selectedTenantId" class="tenant-options">
        <el-radio
          v-for="item in tenantDialog.options"
          :key="item.tenantId"
          :label="item.tenantId"
          class="tenant-option"
        >
          <div class="tenant-option-body">
            <div class="tenant-option-title">
              <span class="tenant-option-name">{{ resolveTenantDisplayName(item) }}</span>
              <span v-if="item.isRecentLogin" class="tenant-option-badge">最近登录</span>
            </div>
            <div class="tenant-option-meta">
              <span>{{ resolveTenantIdentityText(item) }}</span>
            </div>
          </div>
        </el-radio>
      </el-radio-group>
      <template #footer>
        <el-button @click="tenantDialog.visible = false">取消</el-button>
        <el-button type="primary" @click="confirmTenantLogin">进入企业</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import type { FormRules } from 'element-plus'
import { ChatDotRound } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { setTenantContext } from '@/utils/auth'
import { validateElForm } from '@/utils/form'

type TenantOption = {
  tenantId: number
  tenantInternalId?: number
  tenantName: string
  tenantCode: string
  source: string
  sourceLabel: string
  isRecentLogin?: boolean
}

type PendingTenantAuth = {
  endpoint: string
  payload: Record<string, any>
  fallbackName?: string
}

const router = useRouter()
const config = reactive({
  systemName: localStorage.getItem('systemName') || 'Yara ERP',
  loginPageSlogan: '多租户 SaaS 数字化管理平台',
  loginPageDesc: '支持短信验证码登录、账号密码登录与注册加入，登录后按企业独立隔离。',
  loginFormTitle: '登录 Yara OA+ERP',
  loginTip: '登录后可切换企业',
  loginBtnText: '登录',
  loginSlideHint: '拖动滑块完成安全验证',
  loginSlidePromptText: '请完成安全验证',
  loginSlideVerifiedText: '验证已完成',
  loginTabSms: '短信登录',
  loginTabPassword: '账号密码登录',
  loginTabRegister: '注册加入',
  loginWechatEntryText: '微信快捷登录',
  loginMobilePlaceholder: '请输入手机号',
  loginAccountPlaceholder: '请输入账号/手机号/邮箱',
  loginPasswordPlaceholder: '请输入密码',
  loginCodePlaceholder: '请输入短信验证码',
  loginCodeButtonText: '获取验证码',
  loginRegisterTip: '未开放企业编码加入时，可联系管理员通过手机号邀请。',
  brandFeature1Title: '企业邀请',
  brandFeature1Desc: '管理员按手机号邀请，成员登录后自动加入对应租户。',
  brandFeature2Title: '自主注册',
  brandFeature2Desc: '可创建新企业，也可通过企业编码或邀请码加入已有企业。',
  brandFeature3Title: '多端协同',
  brandFeature3Desc: '统一账号体系，登录后按企业维度隔离数据与权限。'
})

const activeTab = ref('sms')
const smsCountdown = ref(0)
const registerCountdown = ref(0)
const smsFormRef = ref()
const accountFormRef = ref()
const registerFormRef = ref()

const smsForm = reactive({ mobile: '', code: '' })
const accountForm = reactive({ identifier: '', password: '' })
const registerForm = reactive({
  mobile: '',
  code: '',
  realName: '',
  password: '',
  mode: 'CREATE',
  tenantName: '',
  tenantCode: '',
  joinTenantCode: '',
  inviteCode: ''
})

const tenantDialog = reactive({
  visible: false,
  selectedTenantId: undefined as number | undefined,
  options: [] as TenantOption[],
  pendingAuth: null as PendingTenantAuth | null
})

const normalizeTenantOptions = (items: any[]): TenantOption[] => {
  return (Array.isArray(items) ? items : []).map((item: any) => ({
    tenantId: Number(item?.tenantId || 0),
    tenantInternalId: Number(item?.tenantInternalId || item?.tenantIdInternal || item?.internalTenantId || 0) || undefined,
    tenantName: String(item?.tenantName || item?.name || '').trim(),
    tenantCode: String(item?.tenantCode || item?.code || '').trim(),
    source: String(item?.source || '').trim(),
    sourceLabel: String(item?.sourceLabel || '').trim(),
    isRecentLogin: Boolean(item?.isRecentLogin)
  }))
}

const resolveTenantDisplayName = (item: TenantOption) => {
  const name = String(item?.tenantName || '').trim()
  if (name && !/^\d+$/.test(name)) {
    return name
  }
  const code = String(item?.tenantCode || '').trim()
  if (code) {
    return code
  }
  return `租户 ${item?.tenantId || '-'}`
}

const resolveTenantIdentityText = (item: TenantOption) => {
  const parts = [`租户 ID:${item?.tenantId || '-'}`]
  if (item?.tenantInternalId && item.tenantInternalId !== item.tenantId) {
    parts.push(`内部 ID:${item.tenantInternalId}`)
  }
  return parts.join(' · ')
}

const sliderState = reactive({
  challengeId: '',
  verifyToken: '',
  action: 'AUTH_LOGIN',
  percent: 0,
  dragging: false,
  startAt: 0,
  elapsedMs: 0,
  verified: false,
  verifying: false
})

const mobilePattern = /^1\d{10}$/
const tenantCodePattern = /^[A-Za-z0-9_-]{2,64}$/

const mobileRule = {
  validator: (_rule: unknown, value: string, callback: (error?: Error) => void) => {
    if (!value || !value.trim()) {
      callback(new Error('请输入手机号'))
      return
    }
    if (!mobilePattern.test(value.trim())) {
      callback(new Error('请输入正确的 11 位手机号'))
      return
    }
    callback()
  },
  trigger: 'blur'
}

const tenantCodeRule = {
  validator: (_rule: unknown, value: string, callback: (error?: Error) => void) => {
    if (!value || !value.trim()) {
      callback()
      return
    }
    if (!tenantCodePattern.test(value.trim())) {
      callback(new Error('企业编码仅支持字母数字中划线下划线'))
      return
    }
    callback()
  },
  trigger: 'blur'
}

const smsRules = reactive<FormRules>({
  mobile: [mobileRule],
  code: [{ required: true, message: '请输入短信验证码', trigger: 'blur' }]
})

const accountRules = reactive<FormRules>({
  identifier: [{ required: true, message: '请输入账号、手机号或邮箱', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
})

const registerRules = reactive<FormRules>({
  mobile: [mobileRule],
  code: [{ required: true, message: '请输入短信验证码', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  mode: [{ required: true, message: '请选择加入方式', trigger: 'change' }],
  tenantName: [{
    validator: (_rule, value, callback) => {
      if (registerForm.mode !== 'CREATE') { callback(); return }
      if (!value || !String(value).trim()) { callback(new Error('请输入企业名称')); return }
      callback()
    },
    trigger: 'blur'
  }],
  tenantCode: [tenantCodeRule],
  joinTenantCode: [{
    validator: (_rule, value, callback) => {
      if (registerForm.mode !== 'JOIN') { callback(); return }
      if (!value?.trim() && !registerForm.inviteCode?.trim()) { callback(new Error('请输入企业编码或邀请码')); return }
      callback()
    },
    trigger: 'blur'
  }, tenantCodeRule],
  inviteCode: [{
    validator: (_rule, value, callback) => {
      if (registerForm.mode !== 'JOIN') { callback(); return }
      if (!value?.trim() && !registerForm.joinTenantCode?.trim()) { callback(new Error('请输入企业编码或邀请码')); return }
      callback()
    },
    trigger: 'blur'
  }]
})

const startCountdown = (target: typeof smsCountdown | typeof registerCountdown) => {
  target.value = 60
  const timer = window.setInterval(() => {
    if (target.value <= 1) {
      window.clearInterval(timer)
      target.value = 0
      return
    }
    target.value -= 1
  }, 1000)
}

const attachSecurityPayload = (payload: Record<string, any>) => ({
  ...payload,
  challengeId: sliderState.challengeId,
  verifyToken: sliderState.verifyToken
})

const detachSliderListeners = () => {
  window.removeEventListener('mousemove', onSliderDragging)
  window.removeEventListener('mouseup', onSliderDragEnd)
  window.removeEventListener('touchmove', onSliderDragging)
  window.removeEventListener('touchend', onSliderDragEnd)
}

const clearSliderProgress = () => {
  detachSliderListeners()
  sliderState.percent = 0
  sliderState.dragging = false
  sliderState.startAt = 0
  sliderState.elapsedMs = 0
  sliderState.verified = false
  sliderState.verifyToken = ''
}

const resetSliderChallenge = async (silent = false) => {
  clearSliderProgress()
  try {
    const response = await request.post('/api/auth/security/slider/challenge', {
      action: sliderState.action
    })
    if (response?.data?.code !== 200) {
      if (!silent) ElMessage.error(response?.data?.msg || '加载安全验证失败')
      return
    }
    const data = response?.data?.data || {}
    sliderState.challengeId = String(data.challengeId || '')
  } catch {
    if (!silent) ElMessage.error('加载安全验证失败，请稍后重试')
  }
}

const ensureSliderVerified = async () => {
  if (sliderState.verified && sliderState.verifyToken && sliderState.challengeId) {
    return true
  }
  ElMessage.warning('请先完成安全验证')
  return false
}

const onSliderTrackClick = () => {
  if (!sliderState.verified) {
    ElMessage.info('请拖动滑块完成验证')
  }
}

const finishSliderVerify = async () => {
  if (sliderState.verifying || sliderState.verified) {
    return
  }
  sliderState.verifying = true
  try {
    const response = await request.post('/api/auth/security/slider/verify', {
      action: sliderState.action,
      challengeId: sliderState.challengeId,
      slidePercent: sliderState.percent,
      elapsedMs: sliderState.elapsedMs
    })
    if (response?.data?.code !== 200) {
      ElMessage.error(response?.data?.msg || '滑块验证失败，请重试')
      await resetSliderChallenge(true)
      return
    }
    const data = response?.data?.data || {}
    sliderState.verifyToken = String(data.verifyToken || '')
    sliderState.verified = Boolean(sliderState.verifyToken)
    sliderState.percent = 100
    ElMessage.success('安全验证通过')
  } catch {
    ElMessage.error('滑块验证失败，请重试')
    await resetSliderChallenge(true)
  } finally {
    sliderState.verifying = false
  }
}

const updateSliderPercent = (clientX: number) => {
  const track = document.querySelector('.slider-track') as HTMLElement | null
  if (!track) return
  const rect = track.getBoundingClientRect()
  const ratio = (clientX - rect.left) / rect.width
  sliderState.percent = Math.max(0, Math.min(100, Math.round(ratio * 100)))
}

const onSliderDragging = (event: MouseEvent | TouchEvent) => {
  if (!sliderState.dragging || sliderState.verified) return
  if (event instanceof TouchEvent) {
    if (!event.touches.length) return
    updateSliderPercent(event.touches[0].clientX)
    return
  }
  updateSliderPercent(event.clientX)
}

const onSliderDragEnd = async () => {
  if (!sliderState.dragging) return
  sliderState.dragging = false
  sliderState.elapsedMs = Math.max(0, Date.now() - sliderState.startAt)
  detachSliderListeners()
  if (sliderState.percent >= 98) {
    sliderState.percent = 100
    await finishSliderVerify()
    return
  }
  sliderState.percent = 0
}

const onSliderDragStart = (event: MouseEvent | TouchEvent) => {
  if (!sliderState.challengeId) {
    ElMessage.warning('安全验证初始化中，请稍后')
    return
  }
  if (sliderState.verified) return
  sliderState.dragging = true
  sliderState.startAt = Date.now()
  sliderState.elapsedMs = 0
  sliderState.percent = 0
  if (event instanceof TouchEvent) {
    if (!event.touches.length) return
    updateSliderPercent(event.touches[0].clientX)
  } else {
    updateSliderPercent(event.clientX)
  }
  window.addEventListener('mousemove', onSliderDragging)
  window.addEventListener('mouseup', onSliderDragEnd)
  window.addEventListener('touchmove', onSliderDragging)
  window.addEventListener('touchend', onSliderDragEnd)
}

const onSliderThumbKeydown = (event: KeyboardEvent) => {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    if (!sliderState.verified) {
      onSliderTrackClick()
    }
  }
}

const persistLogin = async (data: Record<string, any>, fallbackName?: string) => {
  const username = data.username || fallbackName || data.mobile || ''
  const tenantOptions = Array.isArray(data.tenantOptions) ? data.tenantOptions : []
  const resolvedTenantId = String(data.tenantId || '')
  const resolvedTenantName = String(
    tenantOptions.find((item: any) => String(item?.tenantId || '') === resolvedTenantId)?.tenantName
      || data.tenantName
      || ''
  ).trim()
  localStorage.setItem('token', String(data.token || ''))
  localStorage.setItem('userId', String(data.userId || ''))
  localStorage.setItem('mobileOwnerUserId', String(data.mobileOwnerUserId || data.userId || ''))
  localStorage.setItem('username', String(username))
  setTenantContext({
    tenantId: resolvedTenantId,
    tenantName: resolvedTenantName,
    tenantOptions
  })
  if (resolvedTenantId) {
    localStorage.setItem('lastLoginTenantId', resolvedTenantId)
  }
  localStorage.setItem('realName', String(data.realName || username || ''))

  try {
    const sessionRes = await request.get('/api/system/session')
    const sessionData = sessionRes?.data?.data || {}
    const menuPaths = Array.isArray(sessionData.menuPaths) ? sessionData.menuPaths : []
    const permissionKeys = Array.isArray(sessionData.permissionKeys) ? sessionData.permissionKeys : []
    const fieldPermissions = sessionData.fieldPermissions && typeof sessionData.fieldPermissions === 'object' ? sessionData.fieldPermissions : {}
    const resolvedSystemName = String(sessionData.systemName || config.systemName || 'Yara ERP')
    config.systemName = resolvedSystemName
    localStorage.setItem('systemName', resolvedSystemName)
    const normalizedMenuPaths = menuPaths
      .map((path: string) => {
        const routeMap: Record<string, string> = {
          '/dashboard': '/system/dashboard',
          '/project': '/system/projects',
          '/system/user': '/system/users',
          '/forms': '/system/forms',
          '/workflow': '/system/workflow',
          '/approvals': '/system/approvals'
        }
        return routeMap[path] || path
      })
      .filter((path: string) => !!path)
    localStorage.setItem('menuPaths', JSON.stringify(normalizedMenuPaths))
    localStorage.setItem('permissionKeys', JSON.stringify(permissionKeys))
    localStorage.setItem('fieldPermissions', JSON.stringify(fieldPermissions))
    router.push(normalizedMenuPaths[0] || '/system/dashboard')
  } catch {
    localStorage.removeItem('menuPaths')
    localStorage.removeItem('permissionKeys')
    localStorage.removeItem('fieldPermissions')
    router.push('/system/dashboard')
  }
}

const handleAuthResponse = async (response: any, fallbackName?: string) => {
  const payload = response?.data || {}
  if (payload.code !== 200) {
    ElMessage.error(payload.msg || '操作失败')
    return
  }
  const data = payload.data || {}
  if (data.needTenantSelect) {
    tenantDialog.options = normalizeTenantOptions(data.tenantOptions).map(item => ({
      ...item,
      isRecentLogin: String(item?.tenantId || '') === String(localStorage.getItem('lastLoginTenantId') || '')
    }))
    const recentTenant = tenantDialog.options.find(item => item.isRecentLogin)
    tenantDialog.selectedTenantId = Number(recentTenant?.tenantId ?? tenantDialog.options[0]?.tenantId)
    tenantDialog.visible = true
    return
  }
  await persistLogin(data, fallbackName)
  ElMessage.success(payload.msg || '登录成功')
}

const submitAuth = async (endpoint: string, payload: Record<string, any>, fallbackName?: string) => {
  tenantDialog.pendingAuth = { endpoint, payload: { ...payload }, fallbackName }
  const response = await request.post(endpoint, payload)
  await handleAuthResponse(response, fallbackName)
  if (response?.data?.code !== 200 && String(response?.data?.msg || '').includes('验证')) {
    await resetSliderChallenge(true)
  }
  if (response?.data?.code === 200 && !response?.data?.data?.needTenantSelect) {
    await resetSliderChallenge(true)
  }
}

const sendCode = async (scene: 'sms' | 'register') => {
  const verified = await ensureSliderVerified()
  if (!verified) return
  const mobile = scene === 'sms' ? smsForm.mobile : registerForm.mobile
  if (!mobile?.trim()) {
    ElMessage.warning('请先输入手机号')
    return
  }
  if (!mobilePattern.test(mobile.trim())) {
    ElMessage.warning('请输入正确的 11 位手机号')
    return
  }
  const response = await request.post('/api/auth/sms/send', {
    mobile: mobile.trim(),
    bizType: scene === 'sms' ? 'LOGIN' : 'REGISTER',
    tenantCode: scene === 'register' ? registerForm.joinTenantCode || registerForm.tenantCode : undefined,
    inviteCode: scene === 'register' ? registerForm.inviteCode || undefined : undefined,
    challengeId: sliderState.challengeId,
    verifyToken: sliderState.verifyToken
  })
  if (response.data.code !== 200) {
    ElMessage.error(response.data.msg || '验证码发送失败')
    if ((response.data.msg || '').includes('验证')) {
      await resetSliderChallenge(true)
    }
    return
  }
  ElMessage.success(`验证码已发送，模拟验证码：${response?.data?.data?.mockCode}`)
  startCountdown(scene === 'sms' ? smsCountdown : registerCountdown)
}

const submitSmsLogin = async () => {
  const verified = await ensureSliderVerified()
  if (!verified) return
  const valid = await validateElForm(smsFormRef.value, '请输入完整的短信登录信息')
  if (!valid) return
  await submitAuth('/api/auth/login/mobile-code', attachSecurityPayload({ ...smsForm }), smsForm.mobile)
}

const submitAccountLogin = async () => {
  const verified = await ensureSliderVerified()
  if (!verified) return
  const valid = await validateElForm(accountFormRef.value, '请输入完整的账号密码登录信息')
  if (!valid) return
  await submitAuth('/api/login', attachSecurityPayload({ username: accountForm.identifier, password: accountForm.password }), accountForm.identifier)
}

const submitRegister = async () => {
  const verified = await ensureSliderVerified()
  if (!verified) return
  const valid = await validateElForm(registerFormRef.value, '请完善注册信息后再提交')
  if (!valid) return
  await submitAuth('/api/auth/register', attachSecurityPayload({
    ...registerForm,
    mobile: registerForm.mobile.trim(),
    code: registerForm.code.trim(),
    realName: registerForm.realName.trim(),
    password: registerForm.password?.trim() || undefined,
    tenantName: registerForm.mode === 'CREATE' ? registerForm.tenantName?.trim() : undefined,
    tenantCode: registerForm.mode === 'CREATE' ? registerForm.tenantCode?.trim() : undefined,
    joinTenantCode: registerForm.mode === 'JOIN' ? registerForm.joinTenantCode?.trim() : undefined,
    inviteCode: registerForm.mode === 'JOIN' ? registerForm.inviteCode?.trim() : undefined
  }), registerForm.realName || registerForm.mobile)
}

const confirmTenantLogin = async () => {
  if (!tenantDialog.selectedTenantId || !tenantDialog.pendingAuth) {
    ElMessage.warning('请选择企业')
    return
  }
  const { endpoint, payload, fallbackName } = tenantDialog.pendingAuth
  const response = await request.post(endpoint, {
    ...payload,
    tenantId: Number(tenantDialog.selectedTenantId)
  })
  if (response.data.code === 200 && !(response?.data?.data?.needTenantSelect)) {
    tenantDialog.visible = false
  }
  await handleAuthResponse(response, fallbackName)
  if (response?.data?.code !== 200 && String(response?.data?.msg || '').includes('验证')) {
    await resetSliderChallenge(true)
  }
  if (response?.data?.code === 200 && !response?.data?.data?.needTenantSelect) {
    await resetSliderChallenge(true)
  }
}

const toastWechat = () => {
  ElMessage.info('微信登录功能即将开放')
}

const loadLoginConfig = async () => {
  try {
    const res = await request.get('/api/system/public-config')
    const data = res?.data?.data || {}
    Object.assign(config, {
      systemName: data.systemName || config.systemName,
      loginPageSlogan: data.loginPageSlogan || config.loginPageSlogan,
      loginPageDesc: data.loginPageDesc || config.loginPageDesc,
      loginFormTitle: data.loginFormTitle || config.loginFormTitle,
      loginTip: data.loginTip || config.loginTip,
      loginBtnText: data.loginBtnText || config.loginBtnText,
      loginSlideHint: data.loginSlideTip || config.loginSlideHint,
      loginTabSms: data.loginTabSms || config.loginTabSms,
      loginTabPassword: data.loginTabPassword || config.loginTabPassword,
      loginTabRegister: data.loginTabRegister || config.loginTabRegister,
      loginWechatEntryText: data.loginWechatEntryText || config.loginWechatEntryText,
      loginMobilePlaceholder: data.loginMobilePlaceholder || config.loginMobilePlaceholder,
      loginAccountPlaceholder: data.loginAccountPlaceholder || config.loginAccountPlaceholder,
      loginPasswordPlaceholder: data.loginPasswordPlaceholder || config.loginPasswordPlaceholder,
      loginCodePlaceholder: data.loginCodePlaceholder || config.loginCodePlaceholder,
      loginCodeButtonText: data.loginCodeButtonText || config.loginCodeButtonText,
      loginRegisterTip: data.loginRegisterTip || config.loginRegisterTip
    })
    localStorage.setItem('systemName', config.systemName)
  } catch {
    // keep defaults
  }
}

const syncTenantSelection = () => {
  const recent = localStorage.getItem('lastLoginTenantId') || ''
  if (!tenantDialog.options.length) return
  const item = tenantDialog.options.find(option => String(option.tenantId) === recent)
  tenantDialog.selectedTenantId = Number(item?.tenantId || tenantDialog.options[0].tenantId)
}

onMounted(async () => {
  await resetSliderChallenge(true)
  await loadLoginConfig()
  const defaultTenantId = localStorage.getItem('lastLoginTenantId') || ''
  if (defaultTenantId) {
    tenantDialog.selectedTenantId = Number(defaultTenantId)
  }
})

watch(activeTab, async () => {
  await resetSliderChallenge(true)
})

onBeforeUnmount(() => {
  detachSliderListeners()
})
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
  padding: 28px;
  background:
    radial-gradient(circle at top left, rgba(34, 118, 255, 0.18), transparent 32%),
    radial-gradient(circle at bottom right, rgba(18, 184, 134, 0.16), transparent 28%),
    linear-gradient(135deg, #eef5fb 0%, #f7fbff 50%, #edf3f6 100%);
}

.login-shell {
  width: min(1180px, 100%);
  margin: 0 auto;
  min-height: calc(100vh - 56px);
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  gap: 28px;
  align-items: stretch;
}

.brand-panel,
.login-panel {
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(12px);
  box-shadow: 0 18px 48px rgba(23, 48, 78, 0.08);
}

.brand-panel {
  padding: 34px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 28px;
}

.brand-chip {
  display: inline-flex;
  align-items: center;
  padding: 8px 14px;
  border-radius: 999px;
  background: rgba(34, 118, 255, 0.08);
  color: #2563eb;
  font-size: 13px;
  font-weight: 600;
}

.brand-copy h1 {
  margin: 18px 0 14px;
  font-size: clamp(28px, 3.4vw, 44px);
  line-height: 1.18;
  color: #152238;
}

.brand-copy p {
  margin: 0;
  max-width: 42ch;
  font-size: 16px;
  line-height: 1.75;
  color: #5f6d7f;
}

.brand-card-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.brand-card {
  padding: 18px;
  border-radius: 18px;
  background: linear-gradient(180deg, rgba(248, 250, 252, 0.96), rgba(239, 244, 250, 0.96));
  border: 1px solid rgba(216, 226, 238, 0.9);
}

.brand-card h3 {
  margin: 0 0 8px;
  font-size: 15px;
  color: #152238;
}

.brand-card p {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: #66758a;
}

.login-panel {
  padding: 34px;
  display: flex;
  flex-direction: column;
}

.login-panel-head h2 {
  margin: 0;
  font-size: 28px;
  color: #152238;
}

.login-panel-head p {
  margin: 8px 0 0;
  color: #66758a;
}

.slider-verify {
  margin-top: 22px;
}

.slider-verify-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  color: #4d5b6c;
}

.slider-track {
  position: relative;
  height: 42px;
  border-radius: 999px;
  background: #edf2f7;
  overflow: hidden;
  cursor: grab;
  user-select: none;
  touch-action: none;
  transition: box-shadow 0.18s ease, border-color 0.18s ease, background 0.18s ease;
  border: 1px solid transparent;
}

.slider-track:hover {
  border-color: rgba(47, 124, 246, 0.32);
  box-shadow: 0 6px 18px rgba(47, 124, 246, 0.08);
}

.slider-track:active {
  cursor: grabbing;
}

.slider-fill {
  position: absolute;
  inset: 0 auto 0 0;
  background: linear-gradient(90deg, #2f7cf6, #5ca4ff);
  pointer-events: none;
}

.slider-thumb {
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  width: 36px;
  height: 36px;
  border: 0;
  border-radius: 50%;
  background: #fff;
  box-shadow: 0 8px 18px rgba(30, 67, 124, 0.18);
  z-index: 2;
  cursor: grab;
  touch-action: none;
  pointer-events: auto;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}

.slider-thumb:hover,
.slider-thumb:focus-visible {
  border: 1px solid rgba(47, 124, 246, 0.5);
  box-shadow: 0 10px 22px rgba(30, 67, 124, 0.24);
}

.slider-thumb:active {
  cursor: grabbing;
  transform: translate(-50%, -50%) scale(0.98);
}

.slider-label {
  position: relative;
  z-index: 0;
  text-align: center;
  line-height: 42px;
  color: #5b6c7f;
  pointer-events: none;
}

.login-tabs {
  margin-top: 18px;
}

.auth-form {
  padding-top: 10px;
}

.code-row {
  display: flex;
  gap: 10px;
}

.login-btn {
  width: 100%;
  margin-top: 4px;
}

.wechat-entry {
  margin-top: 14px;
  display: flex;
  justify-content: center;
}

.wechat-btn {
  color: #2f7cf6;
}

.register-tip {
  margin: 0 0 12px;
  color: #6b7280;
  font-size: 13px;
}

.tenant-dialog-tip {
  margin-bottom: 14px;
  color: #5f6d7f;
}

.tenant-dialog {
  max-height: calc(100vh - 64px);
}

.tenant-options {
  display: grid;
  gap: 12px;
  flex: 1;
  min-height: 0;
  overflow: auto;
  overflow-x: hidden;
  padding-right: 4px;
}

.tenant-option {
  display: flex;
  align-items: flex-start;
  justify-content: flex-start;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 16px;
  border: 1px solid #dbe5f1;
  background: #fff;
  cursor: pointer;
  min-width: 0;
  white-space: normal;
  margin-right: 0;
  width: 100%;
  min-height: 82px;
}

:deep(.tenant-option.el-radio) {
  align-items: flex-start;
  box-sizing: border-box;
}

.tenant-option :deep(.el-radio__input) {
  flex: 0 0 auto;
  margin-top: 3px;
}

.tenant-option :deep(.el-radio__label) {
  flex: 1;
  min-width: 0;
  width: 100%;
  padding-left: 10px;
  white-space: normal;
  line-height: 1.5;
}

.tenant-option-radio {
  margin-top: 3px;
}

.tenant-option-body {
  flex: 1;
  min-width: 0;
  width: 100%;
}

.tenant-option-title {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  font-weight: 700;
  font-size: 15px;
  color: #1f2937;
}

.tenant-option-name {
  color: #2563eb;
}

.tenant-option-badge {
  padding: 2px 8px;
  border-radius: 999px;
  background: #eef5ff;
  color: #2f7cf6;
  font-size: 12px;
}

.tenant-option-meta {
  margin-top: 6px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  color: #6b7280;
  font-size: 13px;
  line-height: 1.5;
}

.tenant-option-meta span {
  white-space: nowrap;
}

:deep(.tenant-dialog) {
  display: flex;
  flex-direction: column;
}

:deep(.tenant-dialog .el-dialog__body) {
  display: flex;
  flex: 1;
  min-height: 0;
  flex-direction: column;
  padding-top: 8px;
  padding-bottom: 8px;
  overflow: hidden;
}

:deep(.tenant-dialog .el-dialog__footer) {
  padding-top: 4px;
}

@media (max-width: 960px) {
  .login-shell {
    grid-template-columns: 1fr;
  }
  .brand-card-grid {
    grid-template-columns: 1fr;
  }
}
</style>
