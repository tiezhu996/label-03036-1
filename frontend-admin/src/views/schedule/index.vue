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
        </div>
      </div>

      <el-table :data="tableData" border stripe style="width: 100%">
        <el-table-column prop="scheduleDate" label="排班日期" min-width="120" />
        <el-table-column prop="route" label="线路" min-width="100" />
        <el-table-column prop="routeSign" label="路牌" min-width="100" />
        <el-table-column prop="staffNumber" label="职号" min-width="100" />
        <el-table-column prop="staffName" label="姓名" min-width="100" />
        <el-table-column prop="reportTime" label="报到时间" min-width="120" />
        <el-table-column prop="createdAt" label="创建时间" min-width="180" :formatter="formatDate" />
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="userStore.hasModulePermission('schedule_import', 'delete')"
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

    <!-- 新增对话框 -->
    <el-dialog v-model="addDialogVisible" title="新增排班" width="500px">
      <el-form :model="addForm" :rules="addRules" ref="addFormRef" label-width="100px">
        <el-form-item label="排班日期" prop="scheduleDate">
          <el-date-picker
            v-model="addForm.scheduleDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
          />
        </el-form-item>
        <el-form-item label="线路" prop="route">
          <el-select v-model="addForm.route" placeholder="选择线路">
            <el-option v-for="r in routes" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="路牌">
          <el-input v-model="addForm.routeSign" placeholder="请输入路牌编号" />
        </el-form-item>
        <el-form-item label="职号" prop="staffNumber">
          <el-input v-model="addForm.staffNumber" placeholder="请输入职号" />
        </el-form-item>
        <el-form-item label="报到时间">
          <el-time-picker
            v-model="addForm.reportTime"
            format="HH:mm"
            value-format="HH:mm:ss"
            placeholder="选择时间"
          />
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/store/user'
import {
  getScheduleList,
  deleteSchedule,
  createSchedule,
  importSchedule,
  downloadScheduleTemplate,
  type Schedule,
  type ScheduleCreate
} from '@/api/schedule'
import { getRoutes } from '@/api/dailyAttendance'
import dayjs from 'dayjs'

const userStore = useUserStore()
const tableData = ref<Schedule[]>([])
const total = ref(0)
const routes = ref<string[]>([])

// 新增对话框相关
const addDialogVisible = ref(false)
const addLoading = ref(false)
const addFormRef = ref<FormInstance>()

const queryParams = reactive({
  page: 1,
  size: 10,
  date: dayjs().add(1, 'day').format('YYYY-MM-DD'),
  route: ''
})

const addForm = reactive<ScheduleCreate>({
  scheduleDate: dayjs().add(1, 'day').format('YYYY-MM-DD'),
  route: '',
  routeSign: '',
  staffNumber: '',
  reportTime: undefined
})

const addRules: FormRules = {
  scheduleDate: [{ required: true, message: '请选择排班日期', trigger: 'change' }],
  route: [{ required: true, message: '请选择线路', trigger: 'change' }],
  staffNumber: [{ required: true, message: '请输入职号', trigger: 'blur' }]
}

const formatDate = (_row: any, _column: any, cellValue: string) => {
  if (!cellValue) return ''
  return dayjs(cellValue).format('YYYY-MM-DD HH:mm:ss')
}

const fetchData = async () => {
  const res = await getScheduleList(queryParams)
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

const handleAdd = () => {
  // 重置表单
  addForm.scheduleDate = dayjs().add(1, 'day').format('YYYY-MM-DD')
  addForm.route = ''
  addForm.routeSign = ''
  addForm.staffNumber = ''
  addForm.reportTime = undefined
  addDialogVisible.value = true
}

const handleAddSubmit = async () => {
  if (!addFormRef.value) return

  await addFormRef.value.validate(async (valid) => {
    if (!valid) return

    addLoading.value = true
    try {
      await createSchedule(addForm)
      ElMessage.success('新增成功')
      addDialogVisible.value = false
      fetchData()
    } finally {
      addLoading.value = false
    }
  })
}

const handleDelete = async (row: Schedule) => {
  await ElMessageBox.confirm('确定要删除该排班记录吗？', '提示', { type: 'warning' })
  await deleteSchedule(row.id!)
  ElMessage.success('删除成功')
  fetchData()
}

const handleImport = async (file: File) => {
  try {
    const res = await importSchedule(file)
    const { insertCount = 0, failCount = 0 } = res.data
    ElMessage.success(`导入完成: 新增${insertCount}条, 失败${failCount}条`)
    fetchData()
  } catch {
    // error handled by interceptor
  }
  return false
}

const handleDownloadTemplate = async () => {
  const res = await downloadScheduleTemplate()
  const blob = new Blob([res as any], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '隔天班头模板.xlsx'
  a.click()
  window.URL.revokeObjectURL(url)
}

onMounted(() => {
  fetchData()
  fetchRoutes()
})
</script>
