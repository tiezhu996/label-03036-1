import request from '@/utils/request'

export interface Account {
  id?: number
  username: string
  password?: string
  role?: string
  isAdmin?: boolean
  modulePermissions?: ModulePermission[]
  routePermissions?: string[]
  createdAt?: string
  updatedAt?: string
}

export interface ModulePermission {
  moduleName: string
  canView: boolean
  canEdit: boolean
  canDelete: boolean
}

export interface PasswordParams {
  oldPassword: string
  newPassword: string
}

export function getAccountList(params: { page: number; size: number; keyword?: string }) {
  return request.get('/account', { params })
}

export function getAccountById(id: number) {
  return request.get(`/account/${id}`)
}

export function createAccount(data: Account) {
  return request.post('/account', data)
}

export function updateAccount(id: number, data: Account) {
  return request.put(`/account/${id}`, data)
}

export function deleteAccount(id: number) {
  return request.delete(`/account/${id}`)
}

export function changePassword(id: number, data: PasswordParams) {
  return request.put(`/account/${id}/password`, data)
}

export function updatePermissions(id: number, data: Account) {
  return request.put(`/account/${id}/permissions`, data)
}
