import request from '@/utils/request'

export interface Staff {
  id?: number
  name: string
  staffNumber: string
  employeeId: string
  assignedRoute?: string
  createdAt?: string
  updatedAt?: string
}

export function getStaffList(params: { page: number; size: number; keyword?: string }) {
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
