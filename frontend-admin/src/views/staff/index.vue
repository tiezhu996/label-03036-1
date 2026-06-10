<template>
  <div class="page-container">
    <div class="card">
      <div class="table-toolbar">
        <div class="table-toolbar-left">
          <el-input
            v-model="queryParams.keyword"
            placeholder="姓名/职号/员工号"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
          <el-select
            v-model="queryParams.assignedRoute"
            placeholder="所属线路"
            clearable
            style="width: 140px"
            @change="handleSearch"
          >
            <el-option
              v-for="route in routes"
              :key="route"
              :label="route"
              :value="route"
            />
          </el-select>
          <el-select
            v-model="queryParams.employmentStatus"
            placeholder="在职状态"
            clearable
            style="width: 120px"
            @change="handleSearch"
          >
            <el-option
              v-for="(label, value) in EMPLOYMENT_STATUS_MAP"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button
            v-if="userStore.hasModulePermission('staff_management', 'edit')"
            type="primary"
            @click="handleAdd"
          >
            新增
          </el-button>
        </div>
        <div class="table-toolbar-right">
          <el-button @click="handleDownloadTemplate">下载模板</el-button>
          <el-upload
            :show-file-list="false"
            :before-upload="handleImport"
            accept=".xlsx,.xls"
          >
            <el-button>导入</el-button>
          </el-upload>
          <el-button @click="handleExport">导出</el-button>
        </div>
      </div>

      <el-table :data="tableData" border stripe style="width: 100%">
        <el-table-column prop="name" label="姓名" min-width="120" />
        <el-table-column prop="staffNumber" label="职号" min-width="120" />
        <el-table-column prop="employeeId" label="员工号" min-width="120" />
        <el-table-column prop="assignedRoute" label="所属线路" min-width="120" />
        <el-table-column prop="employmentStatus" label="在职状态" min-width="100">
          <template #default="{ row }">
            <el-tag
              :type="getStatusTagType(row.employmentStatus)"
              size="small"
            >
              {{ EMPLOYMENT_STATUS_MAP[row.employmentStatus as EmploymentStatus] || '在职' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="180" :formatter="formatDate" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="userStore.hasModulePermission('staff_management', 'edit')"
              type="primary"
              link
              @click="handleEdit(row)"
            >
              编辑
            </el-button>
            <el-dropdown
              v-if="userStore.hasModulePermission('staff_management', 'edit')"
              @command="(cmd: string) => handleStatusChange(row, cmd as EmploymentStatus)"
            >
              <el-button type="warning" link>改状态</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="active" :disabled="row.employmentStatus === 'active'">在职</el-dropdown-item>
                  <el-dropdown-item command="resigned" :disabled="row.employmentStatus === 'resigned'">离职</el-dropdown-item>
                  <el-dropdown-item command="transferred" :disabled="row.employmentStatus === 'transferred'">调线</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
            <el-button
              v-if="userStore.hasModulePermission('staff_management', 'delete')"
              type="danger"
              link
              @click="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="queryParams.page"
          v-model:page-size="queryParams.size"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑人员' : '新增人员'" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="姓名" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="职号" prop="staffNumber">
          <el-input v-model="form.staffNumber" />
        </el-form-item>
        <el-form-item label="员工号" prop="employeeId">
          <el-input v-model="form.employeeId" />
        </el-form-item>
        <el-form-item label="所属线路" prop="assignedRoute">
          <el-select v-model="form.assignedRoute" clearable style="width: 100%">
            <el-option
              v-for="route in routes"
              :key="route"
              :label="route"
              :value="route"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="在职状态" prop="employmentStatus">
          <el-select v-model="form.employmentStatus" style="width: 100%">
            <el-option
              v-for="(label, value) in EMPLOYMENT_STATUS_MAP"
              :key="value"
              :label="label"
              :value="value"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useUserStore } from '@/store/user'
import {
  getStaffList,
  createStaff,
  updateStaff,
  deleteStaff,
  updateEmploymentStatus,
  importStaff,
  exportStaff,
  downloadStaffTemplate,
  type Staff,
  type EmploymentStatus,
  EMPLOYMENT_STATUS_MAP
} from '@/api/staff'
import { getRoutes } from '@/api/dailyAttendance'
import dayjs from 'dayjs'

const userStore = useUserStore()
const tableData = ref<Staff[]>([])
const total = ref(0)
const routes = ref<string[]>([])
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)
const formRef = ref<FormInstance>()
const currentId = ref<number>()

const queryParams = reactive({
  page: 1,
  size: 10,
  keyword: '',
  assignedRoute: '',
  employmentStatus: ''
})

const form = reactive<Staff>({
  name: '',
  staffNumber: '',
  employeeId: '',
  assignedRoute: '',
  employmentStatus: 'active'
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  staffNumber: [{ required: true, message: '请输入职号', trigger: 'blur' }],
  employeeId: [{ required: true, message: '请输入员工号', trigger: 'blur' }]
}

const formatDate = (_row: any, _column: any, cellValue: string) => {
  if (!cellValue) return ''
  return dayjs(cellValue).format('YYYY-MM-DD HH:mm:ss')
}

const fetchData = async () => {
  const res = await getStaffList(queryParams)
  tableData.value = res.data.records
  total.value = res.data.total
}

const fetchRoutes = async () => {
  const res = await getRoutes()
  routes.value = res.data
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const resetForm = () => {
  form.name = ''
  form.staffNumber = ''
  form.employeeId = ''
  form.assignedRoute = ''
  form.employmentStatus = 'active'
}

const handleAdd = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const handleEdit = (row: Staff) => {
  isEdit.value = true
  currentId.value = row.id
  form.name = row.name
  form.staffNumber = row.staffNumber
  form.employeeId = row.employeeId
  form.assignedRoute = row.assignedRoute || ''
  form.employmentStatus = row.employmentStatus || 'active'
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value?.validate()
  if (!valid) return

  submitLoading.value = true
  try {
    if (isEdit.value && currentId.value) {
      await updateStaff(currentId.value, form)
      ElMessage.success('更新成功')
    } else {
      await createStaff(form)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally {
    submitLoading.value = false
  }
}

const handleDelete = async (row: Staff) => {
  await ElMessageBox.confirm('确定要删除该人员吗？', '提示', { type: 'warning' })
  await deleteStaff(row.id!)
  ElMessage.success('删除成功')
  fetchData()
}

const handleStatusChange = async (row: Staff, status: EmploymentStatus) => {
  const statusLabel = EMPLOYMENT_STATUS_MAP[status]
  await ElMessageBox.confirm(
    `确定要将 ${row.name} 的状态改为「${statusLabel}」吗？`,
    '提示',
    { type: 'warning' }
  )
  await updateEmploymentStatus(row.id!, status)
  ElMessage.success('状态更新成功')
  fetchData()
}

const getStatusTagType = (status?: string): 'success' | 'danger' | 'warning' => {
  if (status === 'active') return 'success'
  if (status === 'resigned') return 'danger'
  if (status === 'transferred') return 'warning'
  return 'success'
}

const handleImport = async (file: File) => {
  try {
    const res = await importStaff(file)
    const { insertCount = 0, updateCount = 0, failCount = 0 } = res.data
    ElMessage.success(`导入完成: 新增${insertCount}条, 更新${updateCount}条, 失败${failCount}条`)
    fetchData()
  } catch {
    // error handled by interceptor
  }
  return false
}

const handleExport = async () => {
  const res = await exportStaff(queryParams.keyword)
  const blob = new Blob([res as any], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '人员信息.xlsx'
  a.click()
  window.URL.revokeObjectURL(url)
}

const handleDownloadTemplate = async () => {
  const res = await downloadStaffTemplate()
  const blob = new Blob([res as any], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '人员信息模板.xlsx'
  a.click()
  window.URL.revokeObjectURL(url)
}

onMounted(() => {
  fetchData()
  fetchRoutes()
})
</script>
