import request from '@/utils/request'

export type StaffStatus = 'active' | 'resigned' | 'transferred'

export const StaffStatusLabel: Record<StaffStatus, string> = {
  active: '在职',
  resigned: '离职',
  transferred: '调线'
}

export interface Staff {
  id?: number
  name: string
  staffNumber: string
  employeeId: string
  assignedRoute?: string
  status?: StaffStatus
  createdAt?: string
  updatedAt?: string
}

export interface GetStaffListParams {
  page: number
  size: number
  keyword?: string
  route?: string
  status?: StaffStatus | ''
}

export function getStaffList(params: GetStaffListParams) {
  return request.get('/staff', { params })
}

export function getStaffById(id: number) {
  return request.get(`/staff/${id}`)
}

export function getAvailableStaff() {
  return request.get<Staff[]>('/staff/available')
}

export function createStaff(data: Staff) {
  return request.post('/staff', data)
}

export function updateStaff(id: number, data: Staff) {
  return request.put(`/staff/${id}`, data)
}

export function updateStaffStatus(id: number, status: StaffStatus) {
  return request.put(`/staff/${id}/status`, { status })
}

export function deleteStaff(id: number) {
  return request.delete(`/staff/${id}`)
}

export function importStaff(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/staff/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportStaff(keyword?: string, route?: string, status?: StaffStatus | '') {
  return request.get('/staff/export', {
    params: { keyword, route, status },
    responseType: 'blob'
  })
}

export function downloadStaffTemplate() {
  return request.get('/staff/template', { responseType: 'blob' })
}
