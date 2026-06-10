import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, logout as logoutApi, getCurrentUser, type UserInfo } from '@/api/auth'
import router from '@/router'

export const useUserStore = defineStore('user', () => {
  const userInfo = ref<UserInfo | null>(null)

  const isLoggedIn = computed(() => !!userInfo.value)
  const isAdmin = computed(() => userInfo.value?.isAdmin || false)

  const hasModulePermission = (moduleName: string, action: string = 'view') => {
    if (!userInfo.value) return false
    if (userInfo.value.isAdmin) return true
    
    const permission = userInfo.value.modulePermissions?.find(
      p => p.moduleName === moduleName
    )
    if (!permission) return false
    
    switch (action) {
      case 'view': return permission.canView
      case 'edit': return permission.canEdit
      case 'delete': return permission.canDelete
      default: return false
    }
  }

  const getRoutePermissions = () => {
    if (!userInfo.value) return []
    return userInfo.value.routePermissions || []
  }

  const login = async (username: string, password: string) => {
    const res = await loginApi({ username, password })
    userInfo.value = res.data
    router.push('/')
  }

  const logout = async () => {
    await logoutApi()
    userInfo.value = null
    router.push('/login')
  }

  const fetchUserInfo = async () => {
    try {
      const res = await getCurrentUser()
      userInfo.value = res.data
    } catch {
      userInfo.value = null
    }
  }

  return {
    userInfo,
    isLoggedIn,
    isAdmin,
    hasModulePermission,
    getRoutePermissions,
    login,
    logout,
    fetchUserInfo
  }
})
