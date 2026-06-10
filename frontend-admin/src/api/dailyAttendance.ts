import request from '@/utils/request'

export interface DailyAttendance {
  id?: number
  attendanceDate: string
  route: string
  vehicleNumber?: string
  routeSign?: string
  staffNumber: string
  staffName?: string
  shiftType?: string
  reportTime?: string
  stopTime?: string
  departureTime?: string
  arrivalTime?: string
  mealTime?: number
  maintenanceTime?: number
  otherTime?: number
  dailyWorkHours?: number
  createdAt?: string
  updatedAt?: string
}

export interface AttendanceUpdate {
  stopTime?: string
  departureTime?: string
  arrivalTime?: string
  mealTime?: number
  maintenanceTime?: number
  otherTime?: number
}

export interface AttendanceCreate {
  attendanceDate: string
  route: string
  vehicleNumber?: string
  routeSign?: string
  staffNumber: string
  shiftType?: string
  reportTime: string
  stopTime?: string
  departureTime?: string
  arrivalTime?: string
  mealTime?: number
  maintenanceTime?: number
  otherTime?: number
}

export function createAttendance(data: AttendanceCreate) {
  return request.post<DailyAttendance>('/daily-attendance', data)
}

export function getAttendanceList(params: {
  page: number
  size: number
  date?: string
  route?: string
  sortField?: string
  sortOrder?: string
}) {
  return request.get('/daily-attendance', { params })
}

export function getAttendanceById(id: number) {
  return request.get(`/daily-attendance/${id}`)
}

export function updateAttendance(id: number, data: AttendanceUpdate) {
  return request.put(`/daily-attendance/${id}`, data)
}

export function importAttendance(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/daily-attendance/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportAttendance(date?: string, route?: string) {
  return request.get('/daily-attendance/export', {
    params: { date, route },
    responseType: 'blob'
  })
}

export function downloadAttendanceTemplate() {
  return request.get('/daily-attendance/template', { responseType: 'blob' })
}

export function getRoutes() {
  return request.get('/daily-attendance/routes')
}

export function getActiveStaffList() {
  return request.get('/staff', { params: { page: 1, size: 9999, employmentStatus: 'active,transferred' } })
}

export function getTransferredStaffList() {
  return request.get('/staff', { params: { page: 1, size: 9999, employmentStatus: 'transferred' } })
}
