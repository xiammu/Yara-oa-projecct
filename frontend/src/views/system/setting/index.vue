<template>
  <div class="setting-page">
    <section class="setting-hero">
      <div>
        <p class="hero-kicker">System Dictionary</p>
        <h1>系统设置</h1>
        <p>集中维护项目模块使用的系统字典。安全治理与操作审计已拆分为独立二级菜单，便于分别查看与维护。</p>
      </div>
      <div class="hero-meta">
        <span>当前租户：{{ currentTenantId }}</span>
        <span>当前页面：系统字典</span>
      </div>
    </section>

    <el-card shadow="never" class="dict-card">
      <template #header>
        <div class="card-head">
          <div>
            <h3>项目字典管理</h3>
            <p>包含项目状态、项目阶段、风险等级、项目类型。没有 setting:update 权限时仅可查看。</p>
          </div>
          <el-button @click="loadGroups">刷新</el-button>
        </div>
      </template>

      <el-skeleton v-if="loading && !groups.length" :rows="8" animated />

      <el-empty v-else-if="!groups.length" description="暂无系统字典" />

      <el-tabs v-else v-model="activeTab">
        <el-tab-pane
          v-for="group in groups"
          :key="group.typeCode"
          :label="group.typeName"
          :name="group.typeCode"
        >
          <div class="group-head">
            <div>
              <strong>{{ group.typeName }}</strong>
              <p>字典编码：{{ group.typeCode }}</p>
            </div>
            <div class="group-actions">
              <el-button v-if="canEdit" type="primary" plain @click="addRow(group)">新增字典项</el-button>
              <el-button v-if="canEdit" type="primary" :loading="saving && savingType === group.typeCode" @click="saveGroup(group)">
                保存当前分组
              </el-button>
            </div>
          </div>

          <el-table :data="group.items" border stripe>
            <el-table-column label="字典值" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.itemValue" :disabled="!canEdit" maxlength="64" />
              </template>
            </el-table-column>
            <el-table-column label="显示名称" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.itemLabel" :disabled="!canEdit" maxlength="120" />
              </template>
            </el-table-column>
            <el-table-column label="排序" width="120">
              <template #default="{ row }">
                <el-input-number v-model="row.sort" :disabled="!canEdit" :min="0" />
              </template>
            </el-table-column>
            <el-table-column label="启用" width="100">
              <template #default="{ row }">
                <el-switch v-model="row.enabled" :disabled="!canEdit" />
              </template>
            </el-table-column>
            <el-table-column label="备注" min-width="260">
              <template #default="{ row }">
                <el-input v-model="row.remark" :disabled="!canEdit" maxlength="255" />
              </template>
            </el-table-column>
            <el-table-column v-if="canEdit" label="操作" width="100" fixed="right">
              <template #default="{ $index }">
                <el-button link type="danger" @click="removeRow(group, $index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasPerm } from '@/utils/auth'
import { currentTenantLabel } from '@/utils/auth'

interface DictItem {
  id?: number
  itemValue: string
  itemLabel: string
  sort: number
  enabled: boolean
  remark: string
}

interface DictGroup {
  typeCode: string
  typeName: string
  items: DictItem[]
}

const currentTenantId = computed(() => currentTenantLabel())
const loading = ref(false)
const saving = ref(false)
const savingType = ref('')
const activeTab = ref('')
const groups = ref<DictGroup[]>([])
const canEdit = computed(() => hasPerm('setting:update'))

const loadGroups = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/system/options')
    const data = res?.data?.data || {}
    const incomingGroups = (data.groups || []).map((group: any) => ({
      typeCode: group.typeCode,
      typeName: group.typeName,
      items: (group.items || []).map((item: any) => ({
        id: item.id,
        itemValue: item.itemValue || '',
        itemLabel: item.itemLabel || '',
        sort: Number(item.sort || 0),
        enabled: item.enabled !== false,
        remark: item.remark || ''
      }))
    }))
    groups.value = incomingGroups.filter((group: DictGroup) => group.typeCode !== 'platform_config')
    if (!activeTab.value && groups.value.length) {
      activeTab.value = groups.value[0].typeCode
    }
  } finally {
    loading.value = false
  }
}

const addRow = (group: DictGroup) => {
  group.items.push({
    itemValue: '',
    itemLabel: '',
    sort: group.items.length + 1,
    enabled: true,
    remark: ''
  })
}

const removeRow = async (group: DictGroup, index: number) => {
  await ElMessageBox.confirm('确认删除当前字典项吗？', '删除字典项', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  group.items.splice(index, 1)
}

const validateGroup = (group: DictGroup) => {
  if (!group.items.length) {
    ElMessage.error('至少保留一个字典项')
    return false
  }
  const values = new Set<string>()
  for (const item of group.items) {
    const itemValue = item.itemValue.trim()
    const itemLabel = item.itemLabel.trim()
    if (!itemValue || !itemLabel) {
      ElMessage.error('字典值和显示名称不能为空')
      return false
    }
    if (values.has(itemValue)) {
      ElMessage.error(`字典值重复：${itemValue}`)
      return false
    }
    values.add(itemValue)
  }
  return true
}

const saveGroup = async (group: DictGroup) => {
  if (!validateGroup(group)) {
    return
  }
  saving.value = true
  savingType.value = group.typeCode
  try {
    const res = await request.put(`/api/system/options/${group.typeCode}`, {
      typeCode: group.typeCode,
      typeName: group.typeName,
      items: group.items.map(item => ({
        itemValue: item.itemValue.trim(),
        itemLabel: item.itemLabel.trim(),
        sort: Number(item.sort || 0),
        enabled: item.enabled,
        remark: item.remark?.trim() || undefined
      }))
    })
    if (res?.data?.code !== 200) {
      ElMessage.error(res?.data?.msg || '保存失败')
      return
    }
    ElMessage.success('字典已保存')
    await loadGroups()
  } finally {
    saving.value = false
    savingType.value = ''
  }
}

onMounted(() => {
  loadGroups()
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

.dict-card {
  border-radius: 22px;
  border: 1px solid #e7edf6;
}

.card-head,
.group-head {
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

.card-head p,
.group-head p {
  margin: 6px 0 0;
  color: #7b8496;
}

.group-head {
  margin-bottom: 14px;
}

.group-actions {
  display: flex;
  gap: 12px;
}

@media (max-width: 768px) {
  .setting-hero,
  .card-head,
  .group-head {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
