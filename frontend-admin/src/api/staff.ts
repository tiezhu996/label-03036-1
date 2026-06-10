import request from '@/utils/request'

/** 在职状态枚举（与后端字符串保持一致） */
export type EmploymentStatus = '在职' | '离职' | '调线'

/** 可选枚举值，便于下拉框使用 */
export const EMPLOYMENT_STATUS_OPTIONS: EmploymentStatus[] = ['在职', '离职', '调线']

export interface Staff {
  id?: number
  name: string
  staffNumber: string
  employeeId: string
  assignedRoute?: string
  /** 在职状态：在职 / 离职 / 调线，新增时不传默认为 在职 */
  employmentStatus?: EmploymentStatus
  createdAt?: string
  updatedAt?: string
}

/** 人员列表查询参数 */
export interface StaffListParams {
  page: number
  size: number
  keyword?: string
  /** 所属线路过滤，与权限范围交集生效 */
  assignedRoute?: string
  /** 在职状态筛选，省略表示全部 */
  employmentStatus?: EmploymentStatus | ''
}

/** 后端通用分页返回结构 */
export interface StaffListResponse {
  records: Staff[]
  total: number
}

/**
 * 后端通用响应包装
 * 实际由 request.ts 的拦截器返回，调用方使用 res.data 获取业务数据
 */
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export function getStaffList(params: StaffListParams): Promise<ApiResult<StaffListResponse>> {
  return request.get('/staff', { params })
}

export function getStaffById(id: number): Promise<ApiResult<Staff>> {
  return request.get(`/staff/${id}`)
}

export function createStaff(data: Staff): Promise<ApiResult<void>> {
  return request.post('/staff', data)
}

export function updateStaff(id: number, data: Staff): Promise<ApiResult<void>> {
  return request.put(`/staff/${id}`, data)
}

export function deleteStaff(id: number): Promise<ApiResult<void>> {
  return request.delete(`/staff/${id}`)
}

export function importStaff(file: File): Promise<ApiResult<{
  insertCount: number
  updateCount: number
  failCount: number
}>> {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/staff/import', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function exportStaff(
  keyword?: string,
  assignedRoute?: string,
  employmentStatus?: EmploymentStatus | ''
): Promise<Blob> {
  return request.get('/staff/export', {
    params: { keyword, assignedRoute, employmentStatus },
    responseType: 'blob'
  })
}

export function downloadStaffTemplate(): Promise<Blob> {
  return request.get('/staff/template', { responseType: 'blob' })
}
