<template>
  <div class="user-list">
    <h2>用户管理</h2>
    <el-table :data="userList">
      <el-table-column prop="id" label="ID" />
      <el-table-column prop="username" label="账号" />
      <el-table-column prop="nickname" label="姓名" />
    </el-table>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'

const userList = ref([])

onMounted(async () => {
  const res = await request.get('/api/system/users')
  userList.value = res.data.data
})
</script>

<style scoped>
.user-list {
  padding: 20px;
}
</style>