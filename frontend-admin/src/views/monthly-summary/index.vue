<template>
  <div class="page-container">
    <div class="stats-row">
      <div class="stat-card">
        <div class="stat-value">{{ statistics.totalStaff || 0 }}</div>
        <div class="stat-label">人员总数</div>
      </div>
      <div class="stat-card">
        <div class="stat-value">{{ statistics.totalWorkHours || 0 }}</div>
        <div class="stat-label">总工时</div>
      </div>
      <div class="stat-card">
        <div class="stat-value">{{ statistics.totalLate || 0 }}</div>
        <div class="stat-label">迟到次数</div>
      </div>
      <div class="stat-card">
        <div class="stat-value">{{ statistics.totalEarlyLeave || 0 }}</div>
        <div class="stat-label">早退次数</div>
      </div>
      <div class="stat-card">
        <div class="stat-value">{{ statistics.totalAbsence || 0 }}</div>
        <div class="stat-label">旷工次数</div>
      </div>
    </div>

    <!-- 图表区域 -->
    <div class="charts-row">
      <div class="chart-card">
        <div class="chart-title">工时排名 TOP10</div>
        <div class="chart-container" ref="workHoursChartRef"></div>
      </div>
      <div class="chart-card">
        <div class="chart-title">考勤状态分布</div>
        <div class="chart-container" ref="attendanceChartRef"></div>
      </div>
    </div>

    <div class="card">
      <div class="table-toolbar">
        <div class="table-toolbar-left">
          <el-date-picker
            v-model="queryMonth"
            type="month"
            placeholder="选择月份"
            value-format="YYYY-MM"
            @change="handleMonthChange"
          />
          <el-input
            v-model="queryParams.staffNumber"
            placeholder="职号"
            clearable
            style="width: 150px"
            @keyup.enter="handleSearch"
          />
          <el-select
            v-model="queryParams.assignedRoute"
            placeholder="所属线路"
            clearable
            style="width: 160px"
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
            placeholder="人员状态（默认排除离职）"
            clearable
            style="width: 200px"
            @change="handleSearch"
          >
            <el-option
              v-for="status in EMPLOYMENT_STATUS_OPTIONS"
              :key="status"
              :label="status"
              :value="status"
            />
          </el-select>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleAggregate">汇总计算</el-button>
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
        <el-table-column prop="staffNumber" label="职号" min-width="100" />
        <el-table-column prop="staffName" label="姓名" min-width="100" />
        <el-table-column prop="year" label="年份" min-width="80" />
        <el-table-column prop="month" label="月份" min-width="80" />
        <el-table-column prop="totalWorkHours" label="总工时" min-width="100" />
        <el-table-column prop="workDays" label="出勤天数" min-width="100" />
        <el-table-column prop="lateCount" label="迟到次数" min-width="100" />
        <el-table-column prop="earlyLeaveCount" label="早退次数" min-width="100" />
        <el-table-column prop="absenceCount" label="旷工次数" min-width="100" />
        <el-table-column label="考勤符号" min-width="200">
          <template #default="{ row }">
            <div class="attendance-symbols">
              <span 
                v-for="(symbol, index) in parseSymbols(row.attendanceSymbols)" 
                :key="index"
                :class="['symbol', getSymbolClass(symbol)]"
                :title="`第${index + 1}天: ${symbol}`"
              >
                {{ symbol }}
              </span>
            </div>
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
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as echarts from 'echarts'
import {
  getMonthlySummaryList,
  getStatistics,
  importMonthlySummary,
  exportMonthlySummary,
  downloadMonthlySummaryTemplate,
  aggregateMonthlySummary,
  type MonthlySummary,
  type MonthlySummaryListParams,
  type MonthlySummaryStatistics
} from '@/api/monthlySummary'
import { EMPLOYMENT_STATUS_OPTIONS } from '@/api/staff'
import { getRoutes } from '@/api/dailyAttendance'
import dayjs from 'dayjs'

const tableData = ref<MonthlySummary[]>([])
const total = ref(0)
const statistics = ref<Partial<MonthlySummaryStatistics>>({})
const routes = ref<string[]>([])
// 默认查询上个月（因为测试数据在上个月）
const lastMonth = dayjs().subtract(1, 'month')
const queryMonth = ref(lastMonth.format('YYYY-MM'))

const workHoursChartRef = ref<HTMLElement>()
const attendanceChartRef = ref<HTMLElement>()
let workHoursChart: echarts.ECharts | null = null
let attendanceChart: echarts.ECharts | null = null

const queryParams = reactive<MonthlySummaryListParams>({
  page: 1,
  size: 10,
  year: lastMonth.year(),
  month: lastMonth.month() + 1,
  staffNumber: '',
  assignedRoute: '',
  employmentStatus: ''
})

const fetchData = async () => {
  const res = await getMonthlySummaryList(queryParams)
  tableData.value = res.data.records
  total.value = res.data.total
}

const fetchStatistics = async () => {
  const res = await getStatistics(
    queryParams.year,
    queryParams.month,
    queryParams.assignedRoute,
    queryParams.employmentStatus
  )
  statistics.value = res.data
  updateCharts()
}

const fetchRoutes = async () => {
  const res = await getRoutes()
  routes.value = res.data
}

const initCharts = () => {
  if (workHoursChartRef.value) {
    workHoursChart = echarts.init(workHoursChartRef.value)
  }
  if (attendanceChartRef.value) {
    attendanceChart = echarts.init(attendanceChartRef.value)
  }
}

const updateCharts = () => {
  // 工时排名图表
  if (workHoursChart && statistics.value.workHoursRanking) {
    const ranking = statistics.value.workHoursRanking || []
    workHoursChart.setOption({
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' }
      },
      grid: {
        left: '3%',
        right: '4%',
        bottom: '3%',
        containLabel: true
      },
      xAxis: {
        type: 'category',
        data: ranking.map((item: any) => item.staffNumber),
        axisLabel: {
          rotate: 45,
          color: '#666'
        }
      },
      yAxis: {
        type: 'value',
        name: '工时(小时)',
        axisLabel: { color: '#666' }
      },
      series: [{
        name: '总工时',
        type: 'bar',
        data: ranking.map((item: any) => item.totalWorkHours),
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#FF7A45' },
            { offset: 1, color: '#FFB38A' }
          ])
        },
        barWidth: '60%'
      }]
    })
  }

  // 考勤状态分布图表
  if (attendanceChart) {
    const { totalLate = 0, totalEarlyLeave = 0, totalAbsence = 0, totalStaff = 0 } = statistics.value
    const normalCount = Math.max(0, (totalStaff * 22) - totalLate - totalEarlyLeave - totalAbsence)
    
    attendanceChart.setOption({
      tooltip: {
        trigger: 'item',
        formatter: '{a} <br/>{b}: {c} ({d}%)'
      },
      legend: {
        orient: 'vertical',
        right: '5%',
        top: 'center',
        textStyle: { color: '#666' }
      },
      series: [{
        name: '考勤状态',
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['40%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 16,
            fontWeight: 'bold'
          }
        },
        labelLine: { show: false },
        data: [
          { value: normalCount, name: '正常', itemStyle: { color: '#52C41A' } },
          { value: totalLate, name: '迟到', itemStyle: { color: '#FAAD14' } },
          { value: totalEarlyLeave, name: '早退', itemStyle: { color: '#FF7A45' } },
          { value: totalAbsence, name: '旷工', itemStyle: { color: '#F5222D' } }
        ]
      }]
    })
  }
}

const handleResize = () => {
  workHoursChart?.resize()
  attendanceChart?.resize()
}

const parseSymbols = (symbolsStr: string): string[] => {
  if (!symbolsStr) return []
  try {
    // 尝试解析JSON格式
    const parsed = JSON.parse(symbolsStr)
    if (Array.isArray(parsed)) {
      return parsed.map((item: any) => item.symbol || item)
    }
  } catch {
    // 降级为逗号分隔格式
    return symbolsStr.split(',')
  }
  return []
}

const getSymbolClass = (symbol: string): string => {
  if (symbol === '√') return 'normal'
  if (symbol === '×') return 'absence'
  if (symbol === '迟' || symbol === '迟早') return 'late'
  if (symbol === '早') return 'early'
  return 'partial'
}

const handleMonthChange = (val: string) => {
  if (val) {
    const [year, month] = val.split('-')
    queryParams.year = parseInt(year)
    queryParams.month = parseInt(month)
  }
  handleSearch()
}

const handleSearch = () => {
  queryParams.page = 1
  fetchData()
  fetchStatistics()
}

const handleAggregate = async () => {
  await ElMessageBox.confirm(
    `确定要汇总${queryParams.year}年${queryParams.month}月的考勤数据吗？`,
    '提示',
    { type: 'warning' }
  )
  await aggregateMonthlySummary(queryParams.year, queryParams.month)
  ElMessage.success('汇总完成')
  fetchData()
  fetchStatistics()
}

const handleImport = async (file: File) => {
  try {
    const res = await importMonthlySummary(file)
    const { insertCount = 0, updateCount = 0, failCount = 0 } = res.data
    ElMessage.success(`导入完成: 新增${insertCount}条, 更新${updateCount}条, 失败${failCount}条`)
    fetchData()
    fetchStatistics()
  } catch {
    // error handled by interceptor
  }
  return false
}

const handleExport = async () => {
  const res = await exportMonthlySummary(
    queryParams.year,
    queryParams.month,
    queryParams.assignedRoute,
    queryParams.employmentStatus
  )
  const blob = new Blob([res as any], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '月度考勤汇总.xlsx'
  a.click()
  window.URL.revokeObjectURL(url)
}

const handleDownloadTemplate = async () => {
  const res = await downloadMonthlySummaryTemplate()
  const blob = new Blob([res as any], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
  const url = window.URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '月度考勤汇总模板.xlsx'
  a.click()
  window.URL.revokeObjectURL(url)
}

onMounted(() => {
  fetchRoutes()
  fetchData()
  fetchStatistics()
  nextTick(() => {
    initCharts()
    updateCharts()
  })
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  workHoursChart?.dispose()
  attendanceChart?.dispose()
})
</script>

<style scoped lang="scss">
.stats-row {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.charts-row {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
  margin-bottom: 16px;
}

.chart-card {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.chart-title {
  font-size: 16px;
  font-weight: 500;
  color: #333;
  margin-bottom: 16px;
}

.chart-container {
  height: 280px;
}

.attendance-symbols {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
}

.symbol {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  font-size: 10px;
  border-radius: 2px;
  
  &.normal {
    background: #E6F7E6;
    color: #52C41A;
  }
  
  &.absence {
    background: #FFF1F0;
    color: #F5222D;
  }
  
  &.late {
    background: #FFF7E6;
    color: #FAAD14;
  }
  
  &.early {
    background: #FFF2E8;
    color: #FF7A45;
  }
  
  &.partial {
    background: #F5F5F5;
    color: #666;
  }
}

@media (max-width: 1200px) {
  .stats-row {
    grid-template-columns: repeat(3, 1fr);
  }
  
  .charts-row {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .stats-row {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
