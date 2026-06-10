import request from '@/utils/request'

export interface MonthlySummary {
  id?: number
  staffNumber: string
  staffName?: string
  year: number
  month: number
  totalWorkHours?: number
  workDays?: number
  lateCount?: number
  earlyLeaveCount?: number
  absenceCount?: number
  attendanceSymbols?: string
  createdAt?: string
  updatedAt?: string
}

export function getMonthlySummaryList(params: {
  page: number
  size: number
  year?: number
  month?: number
  staffNumber?: string
  employmentStatus?: string
}) {
  return request.get('/monthly-summary', { params })
}

export function getStatistics(year?: number, month?: number, employmentStatus?: string) {
  return request.get('/monthly-summary/statistics', { params: { year, month, employmentStatus } })
}

export function importMonthlySummary(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/monthly-summary/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportMonthlySummary(year?: number, month?: number) {
  return request.get('/monthly-summary/export', {
    params: { year, month },
    responseType: 'blob'
  })
}

export function downloadMonthlySummaryTemplate() {
  return request.get('/monthly-summary/template', { responseType: 'blob' })
}

export function aggregateMonthlySummary(year: number, month: number) {
  return request.post('/monthly-summary/aggregate', null, { params: { year, month } })
}
