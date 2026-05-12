<template>
  <el-card shadow="never">
    <template #header>
      <div class="toolbar">
        <div class="toolbar-left">
          <span>平台菜单管理</span>
          <el-button @click="loadList">刷新</el-button>
        </div>
        <el-button v-if="hasPerm('menu:create')" type="primary" @click="openCreate()">新增顶级菜单</el-button>
      </div>
    </template>

    <el-table
      v-loading="loading"
      :data="list"
      border
      row-key="id"
      default-expand-all
      :tree-props="{ children: 'children' }"
    >
      <el-table-column prop="name" label="菜单名称" min-width="180" />
      <el-table-column prop="path" label="菜单路径" min-width="180">
        <template #default="{ row }">{{ row.path || '-' }}</template>
      </el-table-column>
      <el-table-column prop="component" label="组件路径" min-width="180">
        <template #default="{ row }">{{ row.component || '-' }}</template>
      </el-table-column>
      <el-table-column prop="perms" label="权限标识" min-width="180">
        <template #default="{ row }">{{ row.perms || '-' }}</template>
      </el-table-column>
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="row.type === 2 ? 'warning' : 'primary'">
            {{ row.type === 2 ? '按钮' : '菜单' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="位置排序" width="100" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="320" fixed="right">
        <template #default="{ row }">
          <el-button v-if="hasPerm('menu:create') && row.type !== 2" link type="primary" @click="openCreate(row)">新增下级</el-button>
          <el-button v-if="hasPerm('menu:update')" link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="hasPerm('menu:sort')" link type="primary" @click="move(row, 'UP')">上移</el-button>
          <el-button v-if="hasPerm('menu:sort')" link type="primary" @click="move(row, 'DOWN')">下移</el-button>
          <el-button v-if="hasPerm('menu:status')" link type="warning" @click="toggleStatus(row)">{{ row.enabled ? '停用' : '启用' }}</el-button>
          <el-button v-if="hasPerm('menu:delete')" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑菜单' : '新增菜单'" width="620px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="上级菜单">
          <el-select v-model="form.parentId" class="full-width">
            <el-option v-for="item in parentOptions" :key="item.id" :label="`${item.name}（ID:${item.id}）`" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="菜单类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio-button :value="1">菜单</el-radio-button>
            <el-radio-button :value="2">按钮</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="菜单路径" prop="path">
          <el-input v-model="form.path" placeholder="例如 /system/menus，按钮可留空" />
        </el-form-item>
        <el-form-item label="组件路径">
          <el-input v-model="form.component" placeholder="例如 system/MenuList，按钮可留空" />
        </el-form-item>
        <el-form-item label="权限标识" prop="perms">
          <el-input v-model="form.perms" placeholder="例如 menu:manage / menu:update" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="例如 Setting" />
        </el-form-item>
        <el-form-item label="位置排序">
          <el-input-number v-model="form.sort" :min="0" :step="10" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { nextTick, onMounted, reactive, ref } from 'vue'
import type { FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasPerm } from '@/utils/auth'
import { validateElForm } from '@/utils/form'

const loading = ref(false)
const dialogVisible = ref(false)
const list = ref<any[]>([])
const parentOptions = ref<Array<{ id: number; name: string }>>([])
const formRef = ref()
const form = reactive({
  id: null as number | null,
  parentId: 0,
  name: '',
  path: '',
  component: '',
  perms: '',
  icon: '',
  type: 1,
  sort: 10,
  enabled: true
})

const rules = reactive<FormRules>({
  name: [{ required: true, message: '请输入菜单名称', trigger: 'blur' }],
  type: [{ required: true, message: '请选择菜单类型', trigger: 'change' }],
  path: [
    {
      validator: (_rule, value, callback) => {
        if (form.type === 2) {
          callback()
          return
        }
        if (!value || !String(value).trim()) {
          callback(new Error('请输入菜单路径'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  perms: [
    {
      validator: (_rule, value, callback) => {
        if (form.type !== 2) {
          callback()
          return
        }
        if (!value || !String(value).trim()) {
          callback(new Error('请输入按钮权限标识'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
})

const syncAppMenus = () => {
  window.dispatchEvent(new Event('app-menu-changed'))
}

const resetForm = () => {
  form.id = null
  form.parentId = 0
  form.name = ''
  form.path = ''
  form.component = ''
  form.perms = ''
  form.icon = ''
  form.type = 1
  form.sort = 10
  form.enabled = true
}

const loadList = async () => {
  loading.value = true
  try {
    const res = await request.get('/api/system/menus')
    list.value = res?.data?.data?.list || []
    parentOptions.value = res?.data?.data?.parentOptions || []
  } finally {
    loading.value = false
  }
}

const openCreate = (parent?: any) => {
  resetForm()
  if (parent) {
    form.parentId = parent.id
    form.sort = Number(parent.sort || 0) + 10
  }
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const openEdit = (row: any) => {
  form.id = row.id
  form.parentId = Number(row.parentId || 0)
  form.name = row.name || ''
  form.path = row.path || ''
  form.component = row.component || ''
  form.perms = row.perms || ''
  form.icon = row.icon || ''
  form.type = Number(row.type || 1)
  form.sort = Number(row.sort || 0)
  form.enabled = row.enabled !== false
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

const submit = async () => {
  const valid = await validateElForm(formRef.value, '请完善菜单信息后再保存')
  if (!valid) {
    return
  }
  const payload = {
    parentId: form.parentId,
    name: form.name.trim(),
    path: form.path?.trim() || undefined,
    component: form.component?.trim() || undefined,
    perms: form.perms?.trim() || undefined,
    icon: form.icon?.trim() || undefined,
    type: form.type,
    sort: form.sort,
    enabled: form.enabled
  }
  const res = form.id
    ? await request.put(`/api/system/menus/${form.id}`, payload)
    : await request.post('/api/system/menus', payload)
  if (res?.data?.code === 200) {
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await loadList()
    syncAppMenus()
    return
  }
  ElMessage.error(res?.data?.msg || '保存失败')
}

const move = async (row: any, direction: 'UP' | 'DOWN') => {
  const res = await request.put(`/api/system/menus/${row.id}/sort`, { direction })
  if (res?.data?.code === 200) {
    ElMessage.success('排序已更新')
    await loadList()
    syncAppMenus()
    return
  }
  ElMessage.error(res?.data?.msg || '排序失败')
}

const toggleStatus = async (row: any) => {
  const res = await request.put(`/api/system/menus/${row.id}/status`, { enabled: !row.enabled })
  if (res?.data?.code === 200) {
    ElMessage.success('状态已更新')
    await loadList()
    syncAppMenus()
    return
  }
  ElMessage.error(res?.data?.msg || '操作失败')
}

const remove = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确认删除菜单“${row.name}”吗？`, '删除提示', { type: 'warning' })
    const res = await request.delete(`/api/system/menus/${row.id}`)
    if (res?.data?.code === 200) {
      ElMessage.success('删除成功')
      await loadList()
      syncAppMenus()
      return
    }
    ElMessage.error(res?.data?.msg || '删除失败')
  } catch {
    // noop
  }
}

onMounted(loadList)
</script>

<style scoped>
.toolbar,
.toolbar-left {
  display: flex;
  align-items: center;
}

.toolbar {
  justify-content: space-between;
}

.toolbar-left {
  gap: 12px;
  color: #303133;
  font-weight: 600;
}

.full-width {
  width: 100%;
}
</style>
