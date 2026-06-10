import request from '@/utils/request'
import type { ApiResult, EmploymentStatus } from './staff'

/** 月度汇总实体（与后端 MonthlySummary 一致，统一小驼峰） */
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

/** 月度汇总分页查询参数 */
export interface MonthlySummaryListParams {
  page: number
  size: number
  year?: number
  month?: number
  staffNumber?: string
  /** 所属线路过滤 */
  assignedRoute?: string
  /** 在职状态过滤；为空时后端默认排除"离职" */
  employmentStatus?: EmploymentStatus | ''
}

/** 月度汇总分页响应 */
export interface MonthlySummaryListResponse {
  records: MonthlySummary[]
  total: number
}

/** 工时排名条目 */
export interface WorkHoursRankingItem {
  staffNumber: string
  totalWorkHours: number
}

/** 月度汇总统计指标 */
export interface MonthlySummaryStatistics {
  totalStaff: number
  totalWorkHours: number
  totalLate: number
  totalEarlyLeave: number
  totalAbsence: number
  workHoursRanking: WorkHoursRankingItem[]
}

/** 月度汇总导入结果 */
export interface ImportResult {
  insertCount: number
  updateCount: number
  failCount: number
}

export function getMonthlySummaryList(
  params: MonthlySummaryListParams
): Promise<ApiResult<MonthlySummaryListResponse>> {
  return request.get('/monthly-summary', { params })
}

export function getStatistics(
  year?: number,
  month?: number,
  assignedRoute?: string,
  employmentStatus?: EmploymentStatus | ''
): Promise<ApiResult<MonthlySummaryStatistics>> {
  return request.get('/monthly-summary/statistics', {
    params: { year, month, assignedRoute, employmentStatus }
  })
}

export function importMonthlySummary(file: File): Promise<ApiResult<ImportResult>> {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/monthly-summary/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportMonthlySummary(
  year?: number,
  month?: number,
  assignedRoute?: string,
  employmentStatus?: EmploymentStatus | ''
): Promise<Blob> {
  return request.get('/monthly-summary/export', {
    params: { year, month, assignedRoute, employmentStatus },
    responseType: 'blob'
  })
}

export function downloadMonthlySummaryTemplate(): Promise<Blob> {
  return request.get('/monthly-summary/template', { responseType: 'blob' })
}

export function aggregateMonthlySummary(year: number, month: number): Promise<ApiResult<void>> {
  return request.post('/monthly-summary/aggregate', null, { params: { year, month } })
}
