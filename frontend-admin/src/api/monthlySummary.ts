import request from '@/utils/request'
import type { StaffStatus } from './staff'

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

export interface MonthlySummaryListParams {
  page: number
  size: number
  year?: number
  month?: number
  staffNumber?: string
  route?: string
  employmentStatus?: StaffStatus
}

export function getMonthlySummaryList(params: MonthlySummaryListParams) {
  return request.get<{ records: MonthlySummary[]; total: number; size: number; current: number }>(
    '/monthly-summary',
    { params }
  )
}

export function getStatistics(params: { year?: number; month?: number; route?: string; employmentStatus?: StaffStatus }) {
  return request.get<{
    totalStaff: number
    totalWorkHours: number
    totalLate: number
    totalEarlyLeave: number
    totalAbsence: number
    workHoursRanking: { staffNumber: string; staffName?: string; totalWorkHours: number }[]
  }>('/monthly-summary/statistics', { params })
}

export function importMonthlySummary(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post<{ insertCount: number; updateCount: number; failCount: number }>(
    '/monthly-summary/import',
    formData,
    {
      headers: { 'Content-Type': 'multipart/form-data' }
    }
  )
}

export function exportMonthlySummary(params: {
  year?: number
  month?: number
  route?: string
  employmentStatus?: StaffStatus
}) {
  return request.get<Blob>('/monthly-summary/export', {
    params,
    responseType: 'blob'
  })
}

export function downloadMonthlySummaryTemplate() {
  return request.get<Blob>('/monthly-summary/template', { responseType: 'blob' })
}

export function aggregateMonthlySummary(year: number, month: number) {
  return request.post<void>('/monthly-summary/aggregate', null, { params: { year, month } })
}
