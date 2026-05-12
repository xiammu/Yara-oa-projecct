<template>
  <div class="package-page">
    <el-row :gutter="16" class="summary-row">
      <el-col :xs="24" :md="6">
        <el-card shadow="never" class="summary-card">
          <div class="summary-label">当前套餐</div>
          <div class="summary-value">{{ currentSubscription.packageName || '未开通' }}</div>
          <div class="summary-meta">{{ currentSubscription.packageCode || '-' }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="6">
        <el-card shadow="never" class="summary-card">
          <div class="summary-label">订阅状态</div>
          <div class="summary-value">{{ currentSubscription.packageStatus || 'ACTIVE' }}</div>
          <div class="summary-meta">到期时间：{{ currentSubscription.expireTime || '未设置' }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="6">
        <el-card shadow="never" class="summary-card">
          <div class="summary-label">剩余天数</div>
          <div class="summary-value">{{ currentSubscription.daysLeft ?? '-' }}</div>
          <div class="summary-meta">{{ currentSubscription.alertMessage || '套餐能力正常' }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="6">
        <el-card shadow="never" class="summary-card">
          <div class="summary-label">已开通功能</div>
          <div class="summary-value">{{ (currentSubscription.featureCodes || []).length }}</div>
          <div class="summary-meta">表单/流程/项目/审计等能力随套餐同步</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <template #header>
        <div class="toolbar">
          <div>
            <div class="page-title">套餐与计费中心</div>
            <div class="page-desc">打通试用注册、套餐升级、订单支付、发票申请和后台套餐管控。</div>
          </div>
          <div class="toolbar-actions">
            <el-button v-if="platformAdmin && hasPerm('package:create')" type="primary" @click="openPackageCreate">新增套餐</el-button>
            <el-button v-if="hasPerm('billing:order:create')" type="warning" @click="openOrderDialog()">新建订单</el-button>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="套餐模板" name="packages">
          <el-table v-loading="loading.packages" :data="packageList" border>
            <el-table-column prop="name" label="套餐名称" min-width="160" />
            <el-table-column prop="code" label="编码" min-width="120" />
            <el-table-column label="价格/周期" min-width="140">
              <template #default="{ row }">
                {{ row.price }} / {{ row.durationDays }}天
              </template>
            </el-table-column>
            <el-table-column label="配额" min-width="280">
              <template #default="{ row }">
                <div class="quota-cell">
                  <span>用户 {{ row.maxUserCount }}</span>
                  <span>角色 {{ row.maxRoleCount }}</span>
                  <span>表单 {{ row.maxFormCount }}</span>
                  <span>流程 {{ row.maxProcessCount }}</span>
                  <span>项目 {{ row.maxProjectCount }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="功能码" min-width="260">
              <template #default="{ row }">
                <div class="feature-cell">
                  <el-tag v-for="feature in row.features || []" :key="`${row.id}-${feature.featureCode}`" size="small" type="info">
                    {{ feature.featureCode }}
                  </el-tag>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="240" fixed="right">
              <template #default="{ row }">
                <el-button v-if="platformAdmin && hasPerm('package:update')" link type="primary" @click="openPackageEdit(row)">编辑</el-button>
                <el-button v-if="platformAdmin && hasPerm('package:status')" link type="warning" @click="togglePackageStatus(row)">
                  {{ row.enabled ? '停用' : '启用' }}
                </el-button>
                <el-button v-if="hasPerm('billing:order:create')" link type="success" @click="openOrderDialog(row)">订购</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="订单记录" name="orders">
          <el-table v-loading="loading.orders" :data="orders" border>
            <el-table-column prop="orderNo" label="订单号" min-width="180" />
            <el-table-column prop="packageName" label="套餐" min-width="140" />
            <el-table-column prop="orderType" label="类型" width="100" />
            <el-table-column prop="amount" label="金额" width="100" />
            <el-table-column prop="targetExpireTime" label="生效到期时间" min-width="170" />
            <el-table-column prop="orderStatus" label="状态" width="100" />
            <el-table-column prop="createTime" label="创建时间" min-width="160" />
            <el-table-column label="操作" width="220" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.orderStatus === 'PENDING' && hasPerm('billing:order:pay')"
                  link
                  type="warning"
                  @click="mockPayOrder(row)"
                >
                  模拟支付
                </el-button>
                <el-button
                  v-if="row.orderStatus === 'PAID' && hasPerm('billing:invoice:create')"
                  link
                  type="primary"
                  @click="openInvoiceDialog(row)"
                >
                  申请发票
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="发票记录" name="invoices">
          <el-table v-loading="loading.invoices" :data="invoices" border>
            <el-table-column prop="orderNo" label="订单号" min-width="180" />
            <el-table-column prop="title" label="发票抬头" min-width="180" />
            <el-table-column prop="contactName" label="联系人" width="120" />
            <el-table-column prop="amount" label="金额" width="100" />
            <el-table-column prop="taxNo" label="税号" min-width="140" />
            <el-table-column prop="email" label="接收邮箱" min-width="180" />
            <el-table-column prop="status" label="状态" width="100" />
            <el-table-column prop="createTime" label="申请时间" min-width="160" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="功能码清单" name="features">
          <el-table v-loading="loading.features" :data="featureCatalog" border>
            <el-table-column prop="code" label="功能码" min-width="180" />
            <el-table-column prop="module" label="所属模块" min-width="120" />
            <el-table-column prop="method" label="方法" width="90" />
            <el-table-column prop="endpoint" label="接口/模块" min-width="220" />
            <el-table-column prop="description" label="说明" min-width="220" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="packageDialogVisible" :title="packageForm.id ? '编辑套餐' : '新增套餐'" width="980px">
      <el-form ref="packageFormRef" :model="packageForm" :rules="packageRules" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="套餐编码" prop="code">
              <el-input v-model="packageForm.code" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="套餐名称" prop="name">
              <el-input v-model="packageForm.name" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="套餐类型" prop="packageType">
              <el-select v-model="packageForm.packageType" class="full-width">
                <el-option label="试用版" value="TRIAL" />
                <el-option label="标准版" value="STANDARD" />
                <el-option label="企业版" value="ENTERPRISE" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="6">
            <el-form-item label="价格" prop="price">
              <el-input-number v-model="packageForm.price" :min="0" :precision="2" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="有效天数" prop="durationDays">
              <el-input-number v-model="packageForm.durationDays" :min="1" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="排序">
              <el-input-number v-model="packageForm.sort" :min="0" class="full-width" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="国密模式">
              <el-select v-model="packageForm.cryptoMode" class="full-width">
                <el-option label="标准" value="STANDARD" />
                <el-option label="国密" value="GM" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="6"><el-form-item label="用户上限"><el-input-number v-model="packageForm.maxUserCount" :min="0" class="full-width" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="角色上限"><el-input-number v-model="packageForm.maxRoleCount" :min="0" class="full-width" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="表单上限"><el-input-number v-model="packageForm.maxFormCount" :min="0" class="full-width" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="流程上限"><el-input-number v-model="packageForm.maxProcessCount" :min="0" class="full-width" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="6"><el-form-item label="项目上限"><el-input-number v-model="packageForm.maxProjectCount" :min="0" class="full-width" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="试用套餐"><el-switch v-model="packageForm.trialPackage" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="启用"><el-switch v-model="packageForm.enabled" /></el-form-item></el-col>
        </el-row>

        <el-form-item label="功能开关">
          <div class="switch-grid">
            <el-switch v-model="packageForm.approvalCenterEnabled" inline-prompt active-text="审批" inactive-text="审批" />
            <el-switch v-model="packageForm.projectEnabled" inline-prompt active-text="项目" inactive-text="项目" />
            <el-switch v-model="packageForm.operationAuditEnabled" inline-prompt active-text="审计" inactive-text="审计" />
            <el-switch v-model="packageForm.threeMemberSeparationEnabled" inline-prompt active-text="三员" inactive-text="三员" />
            <el-switch v-model="packageForm.privilegeGuardEnabled" inline-prompt active-text="越权" inactive-text="越权" />
          </div>
        </el-form-item>
        <el-form-item label="套餐说明">
          <el-input v-model="packageForm.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="功能码配置">
          <el-table :data="packageForm.features" border class="feature-table">
            <el-table-column prop="featureCode" label="功能码" min-width="180" />
            <el-table-column prop="featureName" label="名称" min-width="140" />
            <el-table-column label="启用" width="90">
              <template #default="{ row }">
                <el-switch v-model="row.enabled" />
              </template>
            </el-table-column>
            <el-table-column label="额度" width="120">
              <template #default="{ row }">
                <el-input-number v-model="row.quotaLimit" :min="0" class="full-width" />
              </template>
            </el-table-column>
            <el-table-column label="备注" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.remark" />
              </template>
            </el-table-column>
          </el-table>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="packageDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="savePackage">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="orderDialogVisible" title="创建升级/续费订单" width="720px">
      <el-form ref="orderFormRef" :model="orderForm" :rules="orderRules" label-width="110px">
        <el-form-item label="当前租户">
          <el-input :model-value="tenantDisplayLabel" readonly />
        </el-form-item>
        <el-form-item label="目标套餐" prop="packageId">
          <el-select v-model="orderForm.packageId" class="full-width">
            <el-option
              v-for="item in packageList.filter(pkg => pkg.enabled)"
              :key="item.id"
              :label="`${item.name}（${item.code}）/ ID:${item.id}`"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="订购类型" prop="orderType">
              <el-select v-model="orderForm.orderType" class="full-width">
                <el-option label="升级" value="UPGRADE" />
                <el-option label="续费" value="RENEW" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="支付渠道" prop="payChannel">
              <el-select v-model="orderForm.payChannel" class="full-width">
                <el-option label="模拟支付" value="MOCK" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="订购天数" prop="durationDays">
          <el-input-number v-model="orderForm.durationDays" :min="1" class="full-width" />
        </el-form-item>
        <el-form-item label="订单备注">
          <el-input v-model="orderForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>

      <div class="dialog-actions">
        <el-button @click="previewOrder">额度预览</el-button>
      </div>

      <el-card v-if="orderPreview" shadow="never" class="preview-card">
        <div class="preview-grid">
          <div>目标套餐：{{ orderPreview.package?.name }}（{{ orderPreview.package?.code }}）</div>
          <div>预计金额：{{ orderPreview.orderAmount }}</div>
          <div>生效到期：{{ orderPreview.targetExpireTime }}</div>
          <div>当前套餐：{{ orderPreview.currentSubscription?.packageName || '-' }}</div>
        </div>
      </el-card>

      <template #footer>
        <el-button @click="orderDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitOrder">创建订单</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="invoiceDialogVisible" title="申请发票" width="640px">
      <el-form ref="invoiceFormRef" :model="invoiceForm" :rules="invoiceRules" label-width="96px">
        <el-form-item label="订单号">
          <el-input v-model="invoiceForm.orderNo" readonly />
        </el-form-item>
        <el-form-item label="发票抬头" prop="title">
          <el-input v-model="invoiceForm.title" />
        </el-form-item>
        <el-form-item label="税号" prop="taxNo">
          <el-input v-model="invoiceForm.taxNo" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="invoiceForm.email" />
        </el-form-item>
        <el-form-item label="联系人" prop="contactName">
          <el-input v-model="invoiceForm.contactName" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="invoiceForm.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="invoiceDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitInvoice">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import type { FormRules } from 'element-plus'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { currentTenantLabel, hasFeatureCode, hasPerm } from '@/utils/auth'
import { validateElForm } from '@/utils/form'

const activeTab = ref('packages')
const platformAdmin = ref(false)
const packageList = ref<any[]>([])
const orders = ref<any[]>([])
const invoices = ref<any[]>([])
const featureCatalog = ref<any[]>([])
const currentSubscription = ref<any>({})
const tenantDisplayLabel = computed(() => currentTenantLabel())

const loading = reactive({
  packages: false,
  orders: false,
  invoices: false,
  features: false
})

const packageDialogVisible = ref(false)
const orderDialogVisible = ref(false)
const invoiceDialogVisible = ref(false)
const orderPreview = ref<any>(null)
const packageFormRef = ref()
const orderFormRef = ref()
const invoiceFormRef = ref()

const packageForm = reactive<any>({
  id: null,
  code: '',
  name: '',
  packageType: 'STANDARD',
  price: 0,
  durationDays: 365,
  trialPackage: false,
  description: '',
  sort: 1,
  enabled: true,
  maxUserCount: 200,
  maxRoleCount: 20,
  maxFormCount: 50,
  maxProcessCount: 50,
  maxProjectCount: 100,
  approvalCenterEnabled: true,
  projectEnabled: true,
  operationAuditEnabled: true,
  threeMemberSeparationEnabled: true,
  privilegeGuardEnabled: true,
  cryptoMode: 'STANDARD',
  features: []
})

const orderForm = reactive<any>({
  tenantId: Number(localStorage.getItem('tenantId') || '0'),
  packageId: null,
  durationDays: 365,
  orderType: 'UPGRADE',
  payChannel: 'MOCK',
  remark: ''
})

const invoiceForm = reactive<any>({
  orderId: null,
  orderNo: '',
  title: '',
  taxNo: '',
  email: '',
  contactName: '',
  remark: ''
})

const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const packageRules = reactive<FormRules>({
  code: [{ required: true, message: '请输入套餐编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入套餐名称', trigger: 'blur' }],
  packageType: [{ required: true, message: '请选择套餐类型', trigger: 'change' }],
  price: [{ required: true, message: '请输入套餐价格', trigger: 'change' }],
  durationDays: [{ required: true, message: '请输入有效天数', trigger: 'change' }]
})

const orderRules = reactive<FormRules>({
  packageId: [{ required: true, message: '请选择目标套餐', trigger: 'change' }],
  orderType: [{ required: true, message: '请选择订购类型', trigger: 'change' }],
  payChannel: [{ required: true, message: '请选择支付渠道', trigger: 'change' }],
  durationDays: [{ required: true, message: '请输入订购天数', trigger: 'change' }]
})

const invoiceRules = reactive<FormRules>({
  title: [{ required: true, message: '请输入发票抬头', trigger: 'blur' }],
  taxNo: [{ required: true, message: '请输入税号', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入接收邮箱', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error('请输入接收邮箱'))
          return
        }
        if (!emailPattern.test(String(value).trim())) {
          callback(new Error('请输入正确的邮箱地址'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  contactName: [{ required: true, message: '请输入联系人', trigger: 'blur' }]
})

const buildFeatureRows = (features?: any[]) => {
  const currentMap = new Map((features || []).map(item => [item.featureCode, item]))
  return featureCatalog.value.map(item => {
    const current = currentMap.get(item.code)
    return {
      featureCode: item.code,
      featureName: current?.featureName || item.description || item.module,
      enabled: current?.enabled !== false,
      quotaLimit: current?.quotaLimit ?? 0,
      remark: current?.remark || ''
    }
  })
}

const resetPackageForm = () => {
  packageForm.id = null
  packageForm.code = ''
  packageForm.name = ''
  packageForm.packageType = 'STANDARD'
  packageForm.price = 0
  packageForm.durationDays = 365
  packageForm.trialPackage = false
  packageForm.description = ''
  packageForm.sort = packageList.value.length + 1
  packageForm.enabled = true
  packageForm.maxUserCount = 200
  packageForm.maxRoleCount = 20
  packageForm.maxFormCount = 50
  packageForm.maxProcessCount = 50
  packageForm.maxProjectCount = 100
  packageForm.approvalCenterEnabled = true
  packageForm.projectEnabled = true
  packageForm.operationAuditEnabled = true
  packageForm.threeMemberSeparationEnabled = true
  packageForm.privilegeGuardEnabled = true
  packageForm.cryptoMode = 'STANDARD'
  packageForm.features = buildFeatureRows()
}

const loadPackages = async () => {
  loading.packages = true
  try {
    const res = await request.get('/api/system/packages')
    const data = res?.data?.data || {}
    platformAdmin.value = data.platformAdmin === true
    currentSubscription.value = data.currentSubscription || {}
    packageList.value = data.list || []
  } finally {
    loading.packages = false
  }
}

const loadOrders = async () => {
  loading.orders = true
  try {
    const res = await request.get('/api/billing/orders')
    orders.value = res?.data?.data?.list || []
  } finally {
    loading.orders = false
  }
}

const loadInvoices = async () => {
  loading.invoices = true
  try {
    const res = await request.get('/api/billing/invoices')
    invoices.value = res?.data?.data?.list || []
  } finally {
    loading.invoices = false
  }
}

const loadFeatureCatalog = async () => {
  loading.features = true
  try {
    const res = await request.get('/api/system/feature-codes')
    featureCatalog.value = res?.data?.data?.list || []
  } finally {
    loading.features = false
  }
}

const refreshSessionPackage = async () => {
  const res = await request.get('/api/system/session')
  const tenantPackage = res?.data?.data?.tenantPackage || {}
  localStorage.setItem('tenantPackage', JSON.stringify(tenantPackage))
  window.dispatchEvent(new CustomEvent('tenant-package-alert', {
    detail: { message: tenantPackage?.alertMessage || '' }
  }))
}

const openPackageCreate = () => {
  resetPackageForm()
  packageDialogVisible.value = true
  nextTick(() => packageFormRef.value?.clearValidate())
}

const openPackageEdit = (row: any) => {
  packageForm.id = row.id
  packageForm.code = row.code
  packageForm.name = row.name
  packageForm.packageType = row.packageType || 'STANDARD'
  packageForm.price = Number(row.price || 0)
  packageForm.durationDays = Number(row.durationDays || 365)
  packageForm.trialPackage = row.trialPackage === true
  packageForm.description = row.description || ''
  packageForm.sort = Number(row.sort || 0)
  packageForm.enabled = row.enabled !== false
  packageForm.maxUserCount = Number(row.maxUserCount || 0)
  packageForm.maxRoleCount = Number(row.maxRoleCount || 0)
  packageForm.maxFormCount = Number(row.maxFormCount || 0)
  packageForm.maxProcessCount = Number(row.maxProcessCount || 0)
  packageForm.maxProjectCount = Number(row.maxProjectCount || 0)
  packageForm.approvalCenterEnabled = row.approvalCenterEnabled !== false
  packageForm.projectEnabled = row.projectEnabled !== false
  packageForm.operationAuditEnabled = row.operationAuditEnabled !== false
  packageForm.threeMemberSeparationEnabled = row.threeMemberSeparationEnabled !== false
  packageForm.privilegeGuardEnabled = row.privilegeGuardEnabled !== false
  packageForm.cryptoMode = row.cryptoMode || 'STANDARD'
  packageForm.features = buildFeatureRows(row.features)
  packageDialogVisible.value = true
  nextTick(() => packageFormRef.value?.clearValidate())
}

const savePackage = async () => {
  const valid = await validateElForm(packageFormRef.value, '请完善套餐信息后再保存')
  if (!valid) {
    return
  }
  const payload = {
    code: packageForm.code.trim(),
    name: packageForm.name.trim(),
    packageType: packageForm.packageType,
    price: Number(packageForm.price || 0),
    durationDays: Number(packageForm.durationDays || 365),
    trialPackage: packageForm.trialPackage,
    description: packageForm.description?.trim() || undefined,
    sort: Number(packageForm.sort || 0),
    enabled: packageForm.enabled,
    maxUserCount: Number(packageForm.maxUserCount || 0),
    maxRoleCount: Number(packageForm.maxRoleCount || 0),
    maxFormCount: Number(packageForm.maxFormCount || 0),
    maxProcessCount: Number(packageForm.maxProcessCount || 0),
    maxProjectCount: Number(packageForm.maxProjectCount || 0),
    approvalCenterEnabled: packageForm.approvalCenterEnabled,
    projectEnabled: packageForm.projectEnabled,
    operationAuditEnabled: packageForm.operationAuditEnabled,
    threeMemberSeparationEnabled: packageForm.threeMemberSeparationEnabled,
    privilegeGuardEnabled: packageForm.privilegeGuardEnabled,
    cryptoMode: packageForm.cryptoMode,
    features: packageForm.features.map((item: any) => ({
      featureCode: item.featureCode,
      featureName: item.featureName,
      enabled: item.enabled,
      quotaLimit: Number(item.quotaLimit || 0),
      remark: item.remark
    }))
  }
  const res = packageForm.id
    ? await request.put(`/api/system/packages/${packageForm.id}`, payload)
    : await request.post('/api/system/packages', payload)
  if (res?.data?.code === 200) {
    ElMessage.success('套餐保存成功')
    packageDialogVisible.value = false
    await loadPackages()
    return
  }
  ElMessage.error(res?.data?.msg || '套餐保存失败')
}

const togglePackageStatus = async (row: any) => {
  const res = await request.put(`/api/system/packages/${row.id}/status`, { enabled: !row.enabled })
  if (res?.data?.code === 200) {
    ElMessage.success('套餐状态已更新')
    await loadPackages()
    return
  }
  ElMessage.error(res?.data?.msg || '操作失败')
}

const openOrderDialog = (row?: any) => {
  orderForm.tenantId = Number(localStorage.getItem('tenantId') || '0')
  orderForm.packageId = row?.id || packageList.value.find(item => item.enabled)?.id || null
  orderForm.durationDays = Number(row?.durationDays || 365)
  orderForm.orderType = 'UPGRADE'
  orderForm.payChannel = 'MOCK'
  orderForm.remark = ''
  orderPreview.value = null
  orderDialogVisible.value = true
  nextTick(() => orderFormRef.value?.clearValidate())
}

const previewOrder = async () => {
  const valid = await validateElForm(orderFormRef.value, '请完善订单信息后再预览')
  if (!valid) {
    return
  }
  const res = await request.post('/api/billing/orders/preview', {
    tenantId: orderForm.tenantId,
    packageId: orderForm.packageId,
    durationDays: Number(orderForm.durationDays || 0)
  })
  if (res?.data?.code === 200) {
    orderPreview.value = res.data.data
    ElMessage.success('额度预览已更新')
    return
  }
  ElMessage.error(res?.data?.msg || '预览失败')
}

const submitOrder = async () => {
  const valid = await validateElForm(orderFormRef.value, '请完善订单信息后再提交')
  if (!valid) {
    return
  }
  const res = await request.post('/api/billing/orders', {
    tenantId: orderForm.tenantId,
    packageId: orderForm.packageId,
    durationDays: Number(orderForm.durationDays || 0),
    orderType: orderForm.orderType,
    payChannel: orderForm.payChannel,
    remark: orderForm.remark?.trim() || undefined
  })
  if (res?.data?.code === 200) {
    ElMessage.success(`订单已创建：${res.data.data.orderNo}`)
    orderDialogVisible.value = false
    await loadOrders()
    activeTab.value = 'orders'
    return
  }
  ElMessage.error(res?.data?.msg || '订单创建失败')
}

const mockPayOrder = async (row: any) => {
  const res = await request.post(`/api/billing/orders/${row.id}/mock-pay`, {
    remark: '前端模拟支付确认'
  })
  if (res?.data?.code === 200) {
    ElMessage.success('支付完成，套餐已生效')
    await Promise.all([loadPackages(), loadOrders(), refreshSessionPackage()])
    return
  }
  ElMessage.error(res?.data?.msg || '支付失败')
}

const openInvoiceDialog = (row: any) => {
  invoiceForm.orderId = row.id
  invoiceForm.orderNo = row.orderNo
  invoiceForm.title = `${currentSubscription.value.packageName || row.packageName || '套餐服务'}发票`
  invoiceForm.taxNo = ''
  invoiceForm.email = ''
  invoiceForm.contactName = localStorage.getItem('realName') || localStorage.getItem('username') || ''
  invoiceForm.remark = ''
  invoiceDialogVisible.value = true
  nextTick(() => invoiceFormRef.value?.clearValidate())
}

const submitInvoice = async () => {
  const valid = await validateElForm(invoiceFormRef.value, '请完善发票信息后再提交')
  if (!valid) {
    return
  }
  const res = await request.post('/api/billing/invoices', {
    orderId: invoiceForm.orderId,
    title: invoiceForm.title.trim(),
    taxNo: invoiceForm.taxNo.trim(),
    email: invoiceForm.email.trim(),
    contactName: invoiceForm.contactName.trim(),
    remark: invoiceForm.remark?.trim() || undefined
  })
  if (res?.data?.code === 200) {
    ElMessage.success('发票申请成功')
    invoiceDialogVisible.value = false
    await loadInvoices()
    activeTab.value = 'invoices'
    return
  }
  ElMessage.error(res?.data?.msg || '发票申请失败')
}

onMounted(async () => {
  await loadFeatureCatalog()
  await Promise.all([loadPackages(), loadOrders(), loadInvoices()])
  if (!hasFeatureCode('PACKAGE_CENTER')) {
    window.dispatchEvent(new CustomEvent('tenant-package-alert', {
      detail: { message: '当前套餐未开通套餐中心，请联系平台管理员处理升级。' }
    }))
  }
})
</script>

<style scoped>
.package-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.summary-row {
  margin-bottom: 0;
}

.summary-card {
  min-height: 132px;
}

.summary-label {
  color: #909399;
  font-size: 13px;
}

.summary-value {
  margin-top: 12px;
  font-size: 26px;
  font-weight: 600;
  color: #303133;
}

.summary-meta {
  margin-top: 10px;
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.toolbar-actions,
.dialog-actions,
.quota-cell,
.feature-cell,
.switch-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.page-desc {
  margin-top: 6px;
  color: #909399;
  font-size: 13px;
}

.quota-cell span {
  color: #606266;
}

.feature-cell {
  gap: 6px;
}

.feature-table {
  width: 100%;
}

.preview-card {
  margin-top: 12px;
  background: #faf6ef;
}

.preview-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 12px;
  color: #606266;
}

.full-width {
  width: 100%;
}
</style>
