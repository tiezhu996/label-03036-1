import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessage } from 'element-plus'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/login/index.vue'),
      meta: { requiresAuth: false }
    },
    {
      path: '/',
      component: () => import('@/views/layout/index.vue'),
      redirect: '/daily-attendance',
      children: [
        {
          path: 'daily-attendance',
          name: 'DailyAttendance',
          component: () => import('@/views/daily-attendance/index.vue'),
          meta: { title: '今日考勤', module: 'daily_attendance' }
        },
        {
          path: 'monthly-summary',
          name: 'MonthlySummary',
          component: () => import('@/views/monthly-summary/index.vue'),
          meta: { title: '月度汇总', module: 'monthly_summary' }
        },
        {
          path: 'schedule',
          name: 'Schedule',
          component: () => import('@/views/schedule/index.vue'),
          meta: { title: '隔天班头', module: 'schedule_import' }
        },
        {
          path: 'staff',
          name: 'Staff',
          component: () => import('@/views/staff/index.vue'),
          meta: { title: '人员信息', module: 'staff_management' }
        },
        {
          path: 'account',
          name: 'Account',
          component: () => import('@/views/account/index.vue'),
          meta: { title: '账号管理', module: 'account_management' }
        }
      ]
    }
  ]
})

router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  
  if (to.meta.requiresAuth === false) {
    next()
    return
  }

  if (!userStore.isLoggedIn) {
    await userStore.fetchUserInfo()
  }

  if (!userStore.isLoggedIn) {
    next('/login')
    return
  }

  const module = to.meta.module as string
  if (module && !userStore.hasModulePermission(module)) {
    // 找到用户有权限访问的第一个模块
    const modules = ['daily_attendance', 'monthly_summary', 'schedule_import', 'staff_management', 'account_management']
    const moduleRoutes: Record<string, string> = {
      'daily_attendance': '/daily-attendance',
      'monthly_summary': '/monthly-summary',
      'schedule_import': '/schedule',
      'staff_management': '/staff',
      'account_management': '/account'
    }
    
    const firstAccessibleModule = modules.find(m => userStore.hasModulePermission(m))
    
    if (firstAccessibleModule && moduleRoutes[firstAccessibleModule] !== to.path) {
      next(moduleRoutes[firstAccessibleModule])
      return
    }
    
    // 如果用户没有任何模块权限，显示无权限页面或登出
    if (!firstAccessibleModule) {
      ElMessage.error('您没有任何模块的访问权限，请联系管理员')
      await userStore.logout()
      return
    }
  }

  next()
})

export default router
