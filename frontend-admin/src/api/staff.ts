import request from '@/utils/request'

export type StaffStatus = 'ACTIVE' | 'RESIGNED' | 'TRANSFERRED'

export interface Staff {
  id?: number
  name: string
  staffNumber: string
  employeeId: string
  assignedRoute?: string
  employmentStatus?: StaffStatus
  createdAt?: string
  updatedAt?: string
}

export interface StaffListParams {
  page: number
  size: number
  keyword?: string
  employmentStatus?: StaffStatus
  assignedRoute?: string
}

export function getStaffList(params: StaffListParams) {
  return request.get<{ records: Staff[]; total: number; size: number; current: number }>('/staff', { params })
}

export function getStaffById(id: number) {
  return request.get<Staff>(`/staff/${id}`)
}

export function getAttendableStaffList(route?: string) {
  return request.get<Staff[]>('/staff/attendable', { params: { route } })
}

export function createStaff(data: Staff) {
  return request.post<void>('/staff', data)
}

export function updateStaff(id: number, data: Staff) {
  return request.put<void>(`/staff/${id}`, data)
}

export function deleteStaff(id: number) {
  return request.delete<void>(`/staff/${id}`)
}

export function importStaff(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<{ insertCount: number; updateCount: number; failCount: number }>('/staff/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportStaff(params: { keyword?: string; employmentStatus?: StaffStatus; assignedRoute?: string }) {
  return request.get<Blob>('/staff/export', {
    params,
    responseType: 'blob'
  })
}

export function downloadStaffTemplate() {
  return request.get<Blob>('/staff/template', { responseType: 'blob' })
}

export const staffStatusOptions: { value: StaffStatus; label: string }[] = [
  { value: 'ACTIVE', label: '在职' },
  { value: 'TRANSFERRED', label: '调线' },
  { value: 'RESIGNED', label: '离职' }
]

export function getStaffStatusLabel(status?: StaffStatus): string {
  if (!status) return '在职'
  const item = staffStatusOptions.find(o => o.value === status)
  return item ? item.label : status
}
