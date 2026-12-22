<template>
  <el-container class="layout-root">
    <el-aside width="200px" class="layout-aside">
      <div class="brand">高校选课 · 教务端</div>
      <el-menu :default-active="route.path" router class="admin-menu">
        <el-menu-item index="/admin/dashboard">总览</el-menu-item>
        <el-menu-item index="/admin/rounds">时间线</el-menu-item>
        <el-menu-item index="/admin/courses">教学班</el-menu-item>
        <el-menu-item index="/admin/import">课程导入</el-menu-item>
        <el-menu-item index="/admin/stats">数据统计</el-menu-item>
        <el-menu-item index="/admin/audit">操作审计</el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="layout-header">
        <div class="user-box">
          <span>{{ auth.user?.displayName || auth.user?.username }}</span>
          <el-button link type="primary" @click="handleLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

function handleLogout() {
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout-root {
  min-height: 100vh;
}
.layout-aside {
  background: #fff;
  border-right: 1px solid #e5e7eb;
}
.brand {
  height: 60px;
  display: flex;
  align-items: center;
  padding: 0 16px;
  font-weight: 700;
  border-bottom: 1px solid #e5e7eb;
}
.admin-menu {
  border-right: none;
}
.layout-header {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  border-bottom: 1px solid #e5e7eb;
  background: #fff;
}
.user-box {
  display: flex;
  align-items: center;
  gap: 8px;
}
.layout-main {
  background: #f5f7fa;
  padding: 16px;
}
</style>