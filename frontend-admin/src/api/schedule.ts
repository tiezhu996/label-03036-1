import request from '@/utils/request'

export interface Schedule {
  id?: number
  scheduleDate: string
  route: string
  routeSign?: string
  staffNumber: string
  staffName?: string
  reportTime?: string
  createdAt?: string
}

export interface ScheduleCreate {
  scheduleDate: string
  route: string
  routeSign?: string
  staffNumber: string
  reportTime?: string
}

export function createSchedule(data: ScheduleCreate) {
  return request.post<Schedule>('/schedule', data)
}

export function getScheduleList(params: {
  page: number
  size: number
  date?: string
  route?: string
}) {
  return request.get('/schedule', { params })
}

export function deleteSchedule(id: number) {
  return request.delete(`/schedule/${id}`)
}

export function importSchedule(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/schedule/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function downloadScheduleTemplate() {
  return request.get('/schedule/template', { responseType: 'blob' })
}
