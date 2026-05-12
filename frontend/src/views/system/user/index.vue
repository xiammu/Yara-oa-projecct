<template>
  <div class="user-container">
    <div class="user-header">
      <h2>用户列表</h2>
      <el-button type="primary" @click="refreshList">刷新</el-button>
    </div>
    <el-table :data="userList" border>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="账号" width="150" />
      <el-table-column prop="nickname" label="姓名" width="150" />
      <el-table-column prop="phone" label="手机号" width="150" />
      <el-table-column prop="status" label="启用" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const userList = ref([])

// 获取用户列表
const getUserList = async () => {
  try {
    const res = await request.get('/api/system/users')
    if (res.data.code === 200) {
      userList.value = res.data.data.list || []
    }
  } catch (error) {
    ElMessage.error('获取用户列表失败')
    console.error(error)
  }
}

// 刷新列表
const refreshList = () => {
  getUserList()
}

// 页面加载时获取数据
onMounted(() => {
  getUserList()
})
</script>

<style scoped>
.user-container {
  padding: 20px;
}

.user-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}
</style>