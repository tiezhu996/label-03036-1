<template>
  <div class="page-container">
    <div class="card">
      <div class="table-toolbar">
        <div class="table-toolbar-left">
          <el-input
            v-model="queryParams.keyword"
            placeholder="用户名"
            clearable
            style="width: 200px"
            @keyup.enter="handleSearch"
          />
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button
            v-if="userStore.hasModulePermission('account_management', 'edit')"
            type="primary"
            @click="handleAdd"
          >
            新增
          </el-button>
        </div>
      </div>

      <el-table :data="tableData" border stripe style="width: 100%">
        <el-table-column prop="username" label="用户名" min-width="150" />
        <el-table-column prop="role" label="角色" min-width="100" />
        <el-table-column label="管理员" min-width="80">
          <template #default="{ row }">
            <el-tag :type="row.isAdmin ? 'success' : 'info'">
              {{ row.isAdmin ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="模块权限" min-width="200">
          <template #default="{ row }">
            <el-tag
              v-for="p in row.modulePermissions"
              :key="p.moduleName"
              size="small"
              style="margin-right: 4px"
            >
              {{ getModuleLabel(p.moduleName) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="线路权限" min-width="200">
          <template #default="{ row }">
            <el-tag
              v-for="route in row.routePermissions"
              :key="route"
              size="small"
              type="warning"
              style="margin-right: 4px"
            >
              {{ route }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" min-width="180" :formatter="formatDate" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="userStore.hasModulePermission('account_management', 'edit')"
              type="primary"
              link
              @click="handleEdit(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="userStore.hasModulePermission('account_management', 'edit')"
              type="primary"
              link
              @click="handlePermission(row)"
            >
              权限
            </el-button>
            <el-button
              v-if="userStore.hasModulePermission('account_management', 'delete')"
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

    <!-- 账号编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑账号' : '新增账号'" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" />
        </el-form-item>
        <el-form-item label="密码" :prop="isEdit ? '' : 'password'">
          <el-input v-model="form.password" type="password" :placeholder="isEdit ? '留空则不修改' : ''" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" style="width: 100%">
            <el-option label="普通用户" value="user" />
            <el-option label="管理员" value="admin" />
          </el-select>
        </el-form-item>
        <el-form-item label="管理员">
          <el-switch v-model="form.isAdmin" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 权限编辑弹窗 -->
    <el-dialog v-model="permissionDialogVisible" title="权限设置" width="700px">
      <el-tabs>
        <el-tab-pane label="模块权限">
          <el-table :data="modulePermissions" border>
            <el-table-column prop="label" label="模块" width="150" />
            <el-table-column label="查看" width="80">
              <template #default="{ row }">
                <el-checkbox v-model="row.canView" />
              </template>
            </el-table-column>
            <el-table-column label="编辑" width="80">
              <template #default="{ row }">
                <el-checkbox v-model="row.canEdit" />
              </template>
            </el-table-column>
            <el-table-column label="删除" width="80">
              <template #default="{ row }">
                <el-checkbox v-model="row.canDelete" />
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="线路权限">
          <el-checkbox-group v-model="selectedRoutes">
            <el-checkbox
              v-for="route in routes"
              :key="route"
              :label="route"
              style="margin-bottom: 8px"
            />
          </el-checkbox-group>
        </el-tab-pane>
      </el-tabs>
      <template #footer>
        <el-button @click="permissionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="permissionLoading" @click="handlePermissionSubmit">确定</el-button>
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
  getAccountList,
  createAccount,
  updateAccount,
  deleteAccount,
  updatePermissions,
  type Account
} from '@/api/account'
import { getRoutes } from '@/api/dailyAttendance'
import dayjs from 'dayjs'

const userStore = useUserStore()
const tableData = ref<Account[]>([])
const total = ref(0)
const routes = ref<string[]>([])
const dialogVisible = ref(false)
const permissionDialogVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)
const permissionLoading = ref(false)
const formRef = ref<FormInstance>()
const currentId = ref<number>()

const moduleList = [
  { name: 'daily_attendance', label: '今日考勤' },
  { name: 'monthly_summary', label: '月度汇总' },
  { name: 'schedule_import', label: '隔天班头' },
  { name: 'staff_management', label: '人员信息' },
  { name: 'account_management', label: '账号管理' }
]

const queryParams = reactive({
  page: 1,
  size: 10,
  keyword: ''
})

const form = reactive<Account>({
  username: '',
  password: '',
  role: 'user',
  isAdmin: false
})

const modulePermissions = ref<any[]>([])
const selectedRoutes = ref<string[]>([])

const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const getModuleLabel = (name: string) => {
  return moduleList.find(m => m.name === name)?.label || name
}

const formatDate = (_row: any, _column: any, cellValue: string) => {
  if (!cellValue) return ''
  return dayjs(cellValue).format('YYYY-MM-DD HH:mm:ss')
}

const fetchData = async () => {
  const res = await getAccountList(queryParams)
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
  form.username = ''
  form.password = ''
  form.role = 'user'
  form.isAdmin = false
}

const handleAdd = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const handleEdit = (row: Account) => {
  isEdit.value = true
  currentId.value = row.id
  form.username = row.username
  form.password = ''
  form.role = row.role || 'user'
  form.isAdmin = row.isAdmin || false
  dialogVisible.value = true
}

const handleSubmit = async () => {
  const valid = await formRef.value?.validate()
  if (!valid) return

  submitLoading.value = true
  try {
    if (isEdit.value && currentId.value) {
      await updateAccount(currentId.value, form)
      ElMessage.success('更新成功')
    } else {
      await createAccount(form)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchData()
  } finally {
    submitLoading.value = false
  }
}

const handlePermission = (row: Account) => {
  currentId.value = row.id
  
  // 初始化模块权限
  modulePermissions.value = moduleList.map(m => {
    const existing = row.modulePermissions?.find(p => p.moduleName === m.name)
    return {
      moduleName: m.name,
      label: m.label,
      canView: existing?.canView || false,
      canEdit: existing?.canEdit || false,
      canDelete: existing?.canDelete || false
    }
  })
  
  // 初始化线路权限
  selectedRoutes.value = row.routePermissions || []
  
  permissionDialogVisible.value = true
}

const handlePermissionSubmit = async () => {
  if (!currentId.value) return
  
  permissionLoading.value = true
  try {
    await updatePermissions(currentId.value, {
      username: '',
      modulePermissions: modulePermissions.value.map(p => ({
        moduleName: p.moduleName,
        canView: p.canView,
        canEdit: p.canEdit,
        canDelete: p.canDelete
      })),
      routePermissions: selectedRoutes.value
    })
    ElMessage.success('权限更新成功')
    permissionDialogVisible.value = false
    fetchData()
  } finally {
    permissionLoading.value = false
  }
}

const handleDelete = async (row: Account) => {
  await ElMessageBox.confirm('确定要删除该账号吗？', '提示', { type: 'warning' })
  await deleteAccount(row.id!)
  ElMessage.success('删除成功')
  fetchData()
}

onMounted(() => {
  fetchData()
  fetchRoutes()
})
</script>
