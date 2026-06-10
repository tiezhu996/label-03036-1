<template>
  <div class="page-container">
    <div class="card">
      <div class="table-toolbar">
        <div class="table-toolbar-left">
          <el-date-picker
            v-model="queryParams.date"
            type="date"
            placeholder="选择日期"
            value-format="YYYY-MM-DD"
            @change="handleSearch"
          />
          <el-select
            v-model="queryParams.route"
            placeholder="选择线路"
            clearable
            @change="handleSearch"
          >
            <el-option
              v-for="route in routes"
              :key="route"
              :label="route"
              :value="route"
            />
          </el-select>
          <el-button type="primary" @click="handleSearch">查询</el-button>
        </div>
        <div class="table-toolbar-right">
          <el-button type="primary" @click="handleAdd">新增</el-button>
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

      <el-table
        :data="tableData"
        border
        stripe
        style="width: 100%"
        @sort-change="handleSortChange"
      >
        <el-table-column prop="attendanceDate" label="日期" min-width="110" />
        <el-table-column prop="route" label="线路" min-width="100" sortable="custom" />
        <el-table-column prop="vehicleNumber" label="车号" min-width="80" />
        <el-table-column prop="routeSign" label="路牌" min-width="80" />
        <el-table-column prop="staffNumber" label="职号" min-width="80" sortable="custom" />
        <el-table-column prop="staffName" label="姓名" min-width="80" />
        <el-table-column prop="shiftType" label="班式" min-width="100" />
        <el-table-column prop="reportTime" label="报到时间" min-width="100" sortable="custom" />
        <el-table-column prop="stopTime" label="停驶时间" min-width="100" />
        <el-table-column prop="departureTime" label="进场开出" min-width="100" />
        <el-table-column prop="arrivalTime" label="进场到达" min-width="100" />
        <el-table-column prop="mealTime" label="吃饭(分)" min-width="80" />
        <el-table-column prop="maintenanceTime" label="例保(分)" min-width="80" />
        <el-table-column prop="otherTime" label="其他(分)" min-width="80" />
        <el-table-column prop="dailyWorkHours" label="工时" min-width="80" sortable="custom" />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="userStore.hasModulePermission('daily_attendance', 'edit')"
              type="primary"
              link
              @click="handleEdit(row)"
            >
              编辑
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

    <el-dialog v-model="dialogVisible" title="编辑考勤" width="500px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="停驶时间">
          <el-time-picker v-model="editForm.stopTime" format="HH:mm" value-format="HH:mm:ss" />
        </el-form-item>
        <el-form-item label="进场开出">
          <el-time-picker v-model="editForm.departureTime" format="HH:mm" value-format="HH:mm:ss" />
        </el-form-item>
        <el-form-item label="进场到达">
          <el-time-picker v-model="editForm.arrivalTime" format="HH:mm" value-format="HH:mm:ss" />
        </el-form-item>
        <el-form-item label="吃饭时间(分)">
          <el-input-number v-model="editForm.mealTime" :min="0" />
        </el-form-item>
        <el-form-item label="例保时间(分)">
          <el-input-number v-model="editForm.maintenanceTime" :min="0" />
        </el-form-item>
        <el-form-item label="其他(分)">
          <el-input-number v-model="editForm.otherTime" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 新增对话框 -->
    <el-dialog v-model="addDialogVisible" title="新增考勤" width="600px">
      <el-form :model="addForm" :rules="addRules" ref="addFormRef" label-width="100px">
        <el-form-item label="考勤日期" prop="attendanceDate">
          <el-date-picker
            v-model="addForm.attendanceDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
          />
        </el-form-item>
        <el-form-item label="线路" prop="route">
          <el-select v-model="addForm.route" placeholder="选择线路" @change="handleRouteChange">
            <el-option v-for="r in routes" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="车号">
          <el-input v-model="addForm.vehicleNumber" placeholder="请输入车号" />
        </el-form-item>
        <el-form-item label="路牌">
          <el-input v-model="addForm.routeSign" placeholder="请输入路牌编号" />
        </el-form-item>
        <el-form-item label="职号" prop="staffNumber">
          <el-select
            v-model="addForm.staffNumber"
            placeholder="选择人员（离职人员不可选）"
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="staff in filteredAvailableStaff"
              :key="staff.staffNumber"
              :label="`${staff.staffNumber} - ${staff.name}${staff.assignedRoute ? ' (' + staff.assignedRoute + ')' : ''}`"
              :value="staff.staffNumber"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="班式">
          <el-select v-model="addForm.shiftType" placeholder="选择班式">
            <el-option label="普通" value="普通" />
            <el-option label="做一休一" value="做一休一" />
            <el-option label="加车" value="加车" />
            <el-option label="加车同路牌" value="加车同路牌" />
          </el-select>
        </el-form-item>
        <el-form-item label="报到时间" prop="reportTime">
          <el-time-picker
            v-model="addForm.reportTime"
            format="HH:mm"
            value-format="HH:mm:ss"
            placeholder="选择时间"
          />
        </el-form-item>
        <el-form-item label="停驶时间">
          <el-time-picker
            v-model="addForm.stopTime"
            format="HH:mm"
            value-format="HH:mm:ss"
            placeholder="选择时间"
          />
        </el-form-item>
        <el-form-item label="进场开出">
          <el-time-picker
            v-model="addForm.departureTime"
            format="HH:mm"
            value-format="HH:mm:ss"
            placeholder="选择时间"
          />
        </el-form-item>
        <el-form-item label="进场到达">
          <el-time-picker
            v-model="addForm.arrivalTime"
            format="HH:mm"
            value-format="HH:mm:ss"
            placeholder="选择时间"
          />
        </el-form-item>
        <el-form-item label="吃饭(分)">
          <el-input-number v-model="addForm.mealTime" :min="0" />
        </el-form-item>
        <el-form-item label="例保(分)">
          <el-input-number v-model="addForm.maintenanceTime" :min="0" />
        </el-form-item>
        <el-form-item label="其他(分)">
          <el-input-number v-model="addForm.otherTime" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="addLoading" @click="handleAddSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/store/user'
import {
  getAttendanceList,
  updateAttendance,
  createAttendance,
  importAttendance,
  exportAttendance,
  downloadAttendanceTemplate,
  getRoutes,
  type DailyAttendance,
  type AttendanceUpdate,
  type AttendanceCreate
} from '@/api/dailyAttendance'
import { getAvailableStaff, type Staff } from '@/api/staff'
import dayjs from 'dayjs'

const userStore = useUserStore()
const tableData = ref<DailyAttendance[]>([])
const total = ref(0)
const routes = ref<string[]>([])
const availableStaff = ref<Staff[]>([])
const dialogVisible = ref(false)
const submitLoading = ref(false)
const currentId = ref<number>()

// 新增对话框相关
const addDialogVisible = ref(false)
const addLoading = ref(false)
const addFormRef = ref<FormInstance>()

const queryParams = reactive({
  page: 1,
  size: 10,
  date: dayjs().format('YYYY-MM-DD'),
  route: '',
  sortField: '',
  sortOrder: ''
})

const editForm = reactive<AttendanceUpdate>({
  stopTime: undefined,
  departureTime: undefined,
  arrivalTime: undefined,
  mealTime: 0,
  maintenanceTime: 0,
  otherTime: 0
})

const addForm = reactive<AttendanceCreate>({
  attendanceDate: dayjs().format('YYYY-MM-DD'),
  route: '',
  vehicleNumber: '',
  routeSign: '',
  staffNumber: '',
  shiftType: '普通',
  reportTime: '',
  stopTime: undefined,
  departureTime: undefined,
  arrivalTime: undefined,
  mealTime: 0,
  maintenanceTime: 0,
  otherTime: 0
})

const addRules: FormRules = {
  attendanceDate: [{ required: true, message: '请选择考勤日期', trigger: 'change' }],
  route: [{ required: true, message: '请选择线路', trigger: 'change' }],
  staffNumber: [{ required: true, message: '请选择人员', trigger: 'change' }],
  reportTime: [{ required: true, message: '请选择报到时间', trigger: 'change' }]
}

const filteredAvailableStaff = computed(() => {
  if (!addForm.route) {
    return availableStaff.value
  }
  return availableStaff.value.filter(s => !s.assignedRoute || s.assignedRoute === addForm.route)
})

const fetchData = async () => {
  const res = await getAttendanceList(queryParams)
  tableData.value = res.data.records
  total.value = res.data.total
}

const fetchRoutes = async () => {
  const res = await getRoutes()
  routes.value = res.data
}

const fetchAvailableStaff = async () => {
  const res = await getAvailableStaff()
  availableStaff.value = res.data
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
}

const handleSortChange = ({ prop, order }: { prop: string; order: string }) => {
  queryParams.sortField = prop
  queryParams.sortOrder = order === 'ascending' ? 'asc' : order === 'descending' ? 'desc' : ''
  fetchData()
}

const handleRouteChange = () => {
  addForm.staffNumber = ''
}

const handleAdd = () => {
  // 检查修改时间限制（非管理员在隔天02:00后不能新增）
  if (!userStore.userInfo?.isAdmin) {
    const today = dayjs()
    const deadline = today.subtract(1, 'day').hour(2).minute(0).second(0)
    addForm.attendanceDate = today.format('YYYY-MM-DD')
  } else {
    addForm.attendanceDate = dayjs().format('YYYY-MM-DD')
  }
  
  // 重置表单
  addForm.route = ''
  addForm.vehicleNumber = ''
  addForm.routeSign = ''
  addForm.staffNumber = ''
  addForm.shiftType = '普通'
  addForm.reportTime = ''
  addForm.stopTime = undefined
  addForm.departureTime = undefined
  addForm.arrivalTime = undefined
  addForm.mealTime = 0
  addForm.maintenanceTime = 0
  addForm.otherTime = 0
  
  addDialogVisible.value = true
}

const handleAddSubmit = async () => {
  if (!addFormRef.value) return
  
  await addFormRef.value.validate(async (valid) => {
    if (!valid) return
    
    // 前端时间限制校验（非管理员）
    if (!userStore.userInfo?.isAdmin) {
      const attendanceDate = dayjs(addForm.attendanceDate)
      const deadline = attendanceDate.add(1, 'day').hour(2).minute(0).second(0)
      if (dayjs().isAfter(deadline)) {
        ElMessage.warning('已超过修改时间限制（隔天02:00），无法新增')
        return
      }
    }
    
    addLoading.value = true
    try {
      await createAttendance(addForm)
      ElMessage.success('新增成功')
      addDialogVisible.value = false
      fetchData()
    } finally {
      addLoading.value = false
    }
  })
}

const handleEdit = (row: DailyAttendance) => {
  // 检查修改时间限制（非管理员在隔天02:00后不能修改）
  if (!userStore.userInfo?.isAdmin) {
    const attendanceDate = dayjs(row.attendanceDate)
    const deadline = attendanceDate.add(1, 'day').hour(2).minute(0).second(0)
    if (dayjs().isAfter(deadline)) {
      ElMessage.warning('已超过修改时间限制（隔天02:00），无法修改')
      return
    }
  }
  
  currentId.value = row.id
  editForm.stopTime = row.stopTime
  editForm.departureTime = row.departureTime
  editForm.arrivalTime = row.arrivalTime
  editForm.mealTime = row.mealTime || 0
  editForm.maintenanceTime = row.maintenanceTime || 0
  editForm.otherTime = row.otherTime || 0
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!currentId.value) return
  submitLoading.value = true
  try {
    await updateAttendance(currentId.value, editForm)
    ElMessage.success('更新成功')
    dialogVisible.value = false
    fetchData()
  } finally {
    submitLoading.value = false
  }
}

const handleImport = async (file: File) => {
  try {
    const res = await importAttendance(file)
    const { insertCount = 0, updateCount = 0, failCount = 0 } = res.data
    ElMessage.success(`导入完成: 新增${insertCount}条, 更新${updateCount}条, 失败${failCount}条`)
    fetchData()
  } catch {
    // error handled by interceptor
  }
  return false
}

const handleExport = async () => {
  const res = await exportAttendance(queryParams.date, queryParams.route)
  const blob = new Blob([res as any], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '今日考勤.xlsx'
  a.click()
  window.URL.revokeObjectURL(url)
}

const handleDownloadTemplate = async () => {
  const res = await downloadAttendanceTemplate()
  const blob = new Blob([res as any], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '今日考勤模板.xlsx'
  a.click()
  window.URL.revokeObjectURL(url)
}

onMounted(() => {
  fetchData()
  fetchRoutes()
  fetchAvailableStaff()
})
</script>
