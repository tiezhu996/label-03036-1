<template>
  <el-container class="layout-container">
    <el-aside width="200px" class="layout-aside">
      <div class="logo">
        <span>考勤管理系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#fff"
        text-color="#333"
        active-text-color="#FF7A45"
      >
        <el-menu-item
          v-for="item in menuItems"
          :key="item.path"
          :index="item.path"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="layout-header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <span class="username">{{ userStore.userInfo?.username }}</span>
          <el-dropdown @command="handleCommand">
            <el-button text>
              <el-icon><ArrowDown /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/store/user'

const route = useRoute()
const userStore = useUserStore()

const menuItems = computed(() => {
  const items = [
    { path: '/daily-attendance', title: '今日考勤', icon: 'Calendar', module: 'daily_attendance' },
    { path: '/monthly-summary', title: '月度汇总', icon: 'DataAnalysis', module: 'monthly_summary' },
    { path: '/schedule', title: '隔天班头', icon: 'Clock', module: 'schedule_import' },
    { path: '/staff', title: '人员信息', icon: 'User', module: 'staff_management' },
    { path: '/account', title: '账号管理', icon: 'Setting', module: 'account_management' }
  ]
  return items.filter(item => userStore.hasModulePermission(item.module))
})

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => {
  const item = menuItems.value.find(m => m.path === route.path)
  return item?.title || ''
})

const handleCommand = (command: string) => {
  if (command === 'logout') {
    userStore.logout()
  }
}
</script>

<style scoped lang="scss">
.layout-container {
  height: 100vh;
}

.layout-aside {
  background: #fff;
  border-right: 1px solid #EEEEEE;
  
  .logo {
    height: 60px;
    display: flex;
    align-items: center;
    justify-content: center;
    border-bottom: 1px solid #EEEEEE;
    
    span {
      font-size: 16px;
      font-weight: 600;
      color: #333;
    }
  }
  
  .el-menu {
    border-right: none;
  }
}

.layout-header {
  background: #fff;
  border-bottom: 1px solid #EEEEEE;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
  
  .username {
    color: #333;
    font-size: 14px;
  }
}

.layout-main {
  background: #F5F7FA;
  padding: 24px;
  overflow-y: auto;
}
</style>
