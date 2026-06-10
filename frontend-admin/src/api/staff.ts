import request from '@/utils/request'

export type EmploymentStatus = 'active' | 'resigned' | 'transferred'

export interface Staff {
  id?: number
  name: string
  staffNumber: string
  employeeId: string
  assignedRoute?: string
  employmentStatus?: EmploymentStatus
  createdAt?: string
  updatedAt?: string
}

export const EMPLOYMENT_STATUS_MAP: Record<EmploymentStatus, string> = {
  active: '在职',
  resigned: '离职',
  transferred: '调线'
}

export function getStaffList(params: { page: number; size: number; keyword?: string; assignedRoute?: string; employmentStatus?: string }) {
  return request.get('/staff', { params })
}

export function getStaffById(id: number) {
  return request.get(`/staff/${id}`)
}

export function createStaff(data: Staff) {
  return request.post('/staff', data)
}

export function updateStaff(id: number, data: Staff) {
  return request.put(`/staff/${id}`, data)
}

export function updateEmploymentStatus(id: number, employmentStatus: EmploymentStatus) {
  return request.put(`/staff/${id}/employment-status`, null, { params: { employmentStatus } })
}

export function getEmploymentStatuses() {
  return request.get('/staff/employment-statuses')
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

export function exportStaff(keyword?: string) {
  return request.get('/staff/export', {
    params: { keyword },
    responseType: 'blob'
  })
}

export function downloadStaffTemplate() {
  return request.get('/staff/template', { responseType: 'blob' })
}
