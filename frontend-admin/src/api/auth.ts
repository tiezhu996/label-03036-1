import request from '@/utils/request'

export interface LoginParams {
  username: string
  password: string
}

export interface UserInfo {
  id: number
  username: string
  role: string
  isAdmin: boolean
  modulePermissions: ModulePermission[]
  routePermissions: string[]
}

export interface ModulePermission {
  moduleName: string
  canView: boolean
  canEdit: boolean
  canDelete: boolean
}

export function login(data: LoginParams) {
  return request.post('/auth/login', data)
}

export function logout() {
  return request.post('/auth/logout')
}

export function getCurrentUser() {
  return request.get('/auth/current', {
    headers: { 'X-Silent-Request': 'true' }
  })
}
