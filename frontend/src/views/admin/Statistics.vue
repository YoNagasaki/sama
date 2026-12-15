<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">成绩统计</div>
        <div class="page-subtitle">按班级与课程维度统计已录入成绩；成绩记录数不等于学生人数</div>
      </div>
      <el-tag v-if="store.roleId === 1" type="warning" effect="plain" round>教师视角 · 仅统计本人所授课程</el-tag>
    </div>

    <div class="card search-card">
      <el-select v-model="filters.className" placeholder="全部班级" clearable style="width: 160px">
        <el-option v-for="item in classOptions" :key="item" :label="item" :value="item" />
      </el-select>
      <el-select v-model="filters.courseName" placeholder="全部课程" clearable style="width: 210px">
        <el-option v-for="item in courseOptions" :key="item.courseId" :label="item.courseName" :value="item.courseName" />
      </el-select>
      <el-button type="primary" @click="load"><el-icon><Search /></el-icon>统计</el-button>
      <el-button @click="resetFilters">重置</el-button>
    </div>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" style="margin-bottom: 16px" />
    <div v-loading="loading">
    <el-empty v-if="!loading && !error && hasLoaded && !data.summary.total" description="暂无统计数据" />
    <div class="stat-grid">
      <div class="stat-card">
        <div class="label">成绩记录数</div>
        <div class="value">{{ data.summary.total }}</div>
        <div class="hint">当前筛选条件下的成绩条数</div>
        <div class="icon" style="background: #eef2ff; color: #3b5bdb"><el-icon><Tickets /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">平均分</div>
        <div class="value">{{ fixed(data.summary.avgScore) }}</div>
        <div class="hint">当前匹配成绩记录的平均值</div>
        <div class="icon" style="background: #ecfdf5; color: #10b981"><el-icon><TrendCharts /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">及格率</div>
        <div class="value">{{ fixed(data.summary.passRate, 1) }}%</div>
        <div class="hint">60 分及以上成绩记录占比</div>
        <div class="icon" style="background: #fff7ed; color: #f59e0b"><el-icon><CircleCheck /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">最高分</div>
        <div class="value">{{ fixed(data.summary.maxScore, 1) }}</div>
        <div class="hint">当前条件下最高成绩</div>
        <div class="icon" style="background: #f0f9ff; color: #0ea5e9"><el-icon><Top /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">最低分</div>
        <div class="value">{{ fixed(data.summary.minScore, 1) }}</div>
        <div class="hint">当前条件下最低成绩</div>
        <div class="icon" style="background: #fef2f2; color: #ef4444"><el-icon><Bottom /></el-icon></div>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="14">
        <div class="chart-card">
          <div class="chart-title">各课程平均分</div>
          <div ref="barRef" class="chart"></div>
        </div>
      </el-col>
      <el-col :xs="24" :lg="10">
        <div class="chart-card">
          <div class="chart-title">成绩分段分布</div>
          <div ref="pieRef" class="chart"></div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="13">
        <div class="card">
          <div class="chart-title" style="margin-bottom: 12px">课程统计</div>
          <el-table :data="data.courseStats" size="small" max-height="320">
            <el-table-column prop="courseName" label="课程" min-width="150" show-overflow-tooltip />
            <el-table-column prop="count" label="成绩条数" width="90" align="center" />
            <el-table-column label="平均分" width="90" align="center">
              <template #default="{ row }">{{ fixed(row.avgScore) }}</template>
            </el-table-column>
            <el-table-column label="及格率" width="90" align="center">
              <template #default="{ row }">{{ fixed(row.passRate, 1) }}%</template>
            </el-table-column>
            <el-table-column label="最高/最低" width="120" align="center">
              <template #default="{ row }">{{ fixed(row.maxScore, 1) }} / {{ fixed(row.minScore, 1) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
      <el-col :xs="24" :lg="11">
        <div class="card">
          <div class="chart-title" style="margin-bottom: 12px">班级统计</div>
          <el-table :data="data.classStats" size="small" max-height="320">
            <el-table-column prop="className" label="班级" min-width="110" />
            <el-table-column prop="count" label="人次" width="80" align="center" />
            <el-table-column label="平均分" width="100" align="center">
              <template #default="{ row }">{{ fixed(row.avgScore) }}</template>
            </el-table-column>
            <el-table-column label="及格率" width="100" align="center">
              <template #default="{ row }">{{ fixed(row.passRate, 1) }}%</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>

    <div class="card table-card">
      <div class="table-toolbar">
        <span class="chart-title">学生总成绩排行</span>
        <span class="tip">当前范围内已录入成绩：总分降序、同分按学号升序，展示前 100 名</span>
      </div>
      <el-table :data="data.studentTotals" size="small" max-height="360">
        <el-table-column label="排名" width="70" align="center">
          <template #default="{ $index }">
            <span class="rank" :class="'rank-' + ($index + 1)">{{ $index + 1 }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="stuNum" label="学号" width="120" />
        <el-table-column prop="stuName" label="姓名" width="110" />
        <el-table-column prop="stuClass" label="班级" width="120" />
        <el-table-column prop="courseCount" label="课程数" width="90" align="center" />
        <el-table-column label="总分" width="110" align="center">
          <template #default="{ row }"><strong>{{ fixed(row.totalScore, 2) }}</strong></template>
        </el-table-column>
        <el-table-column label="平均分" width="110" align="center">
          <template #default="{ row }">{{ fixed(row.avgScore, 2) }}</template>
        </el-table-column>
        <el-table-column label="当前范围已录入成绩全部及格" min-width="200">
          <template #default="{ row }">
            <el-tag :type="allPassed(row) ? 'success' : 'danger'" effect="plain" size="small">
              {{ allPassed(row) ? '全部及格' : '有不及格' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'
import { getStatistics } from '@/api/statistics'
import { listCourses, listMyCourses } from '@/api/course'
import { listClasses } from '@/api/student'
import { useUserStore } from '@/stores/user'
import { fixed } from '@/utils/format'

const store = useUserStore()
const barRef = ref(null)
const pieRef = ref(null)
const classOptions = ref([])
const courseOptions = ref([])
const loading = ref(false)
const error = ref('')
const hasLoaded = ref(false)

let barChart = null
let pieChart = null
let requestId = 0
let disposed = false

const filters = reactive({ className: '', courseName: '' })

const data = reactive({
  summary: { total: 0, avgScore: 0, maxScore: 0, minScore: 0, passRate: 0 },
  distribution: [],
  courseStats: [],
  classStats: [],
  studentTotals: []
})

function allPassed(row) {
  return row.courseCount > 0 && row.minScore >= 60
}

async function load() {
  if (disposed) return
  const currentId = ++requestId
  const query = { className: filters.className, courseName: filters.courseName }
  loading.value = true
  error.value = ''
  hasLoaded.value = false
  clearResult()
  barChart?.clear()
  pieChart?.clear()
  try {
    const result = await getStatistics(query)
    if (currentId !== requestId || disposed) return
    Object.assign(data, result)
    hasLoaded.value = true
    await nextTick()
    if (currentId !== requestId || disposed) return
    renderCharts()
  } catch {
    if (currentId === requestId && !disposed) error.value = '统计查询失败，请重试'
  } finally {
    if (currentId === requestId && !disposed) loading.value = false
  }
}

function clearResult() {
  data.summary = { total: 0, avgScore: 0, maxScore: 0, minScore: 0, passRate: 0 }
  data.distribution = []
  data.courseStats = []
  data.classStats = []
  data.studentTotals = []
}

function resetFilters() {
  filters.className = ''
  filters.courseName = ''
  load()
}

function renderCharts() {
  if (disposed) return
  if (!barChart && barRef.value) {
    barChart = echarts.init(barRef.value)
  }
  if (!pieChart && pieRef.value) {
    pieChart = echarts.init(pieRef.value)
  }
  if (barChart) {
    if (!data.courseStats.length) {
      barChart.clear()
      barChart.setOption(emptyOption())
    } else {
      barChart.setOption({
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: { left: 44, right: 20, top: 32, bottom: 88 },
        xAxis: {
          type: 'category',
          data: data.courseStats.map((item) => item.courseName),
          axisLabel: { interval: 0, rotate: 18, color: '#64748b', fontSize: 11 },
          axisLine: { lineStyle: { color: '#e2e8f0' } }
        },
        yAxis: {
          type: 'value',
          max: 100,
          axisLabel: { color: '#94a3b8' },
          splitLine: { lineStyle: { color: '#eef2f7' } }
        },
        series: [
          {
            name: '平均分',
            type: 'bar',
            barMaxWidth: 36,
            data: data.courseStats.map((item) => Number(item.avgScore.toFixed(2))),
            itemStyle: {
              borderRadius: [8, 8, 0, 0],
              color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                { offset: 0, color: '#4f73ea' },
                { offset: 1, color: '#a5c0ff' }
              ])
            },
            label: { show: true, position: 'top', color: '#475569', fontSize: 11 }
          }
        ]
      })
    }
  }
  if (pieChart) {
    if (!data.distribution.length) {
      pieChart.clear()
      pieChart.setOption(emptyOption())
    } else {
      pieChart.setOption({
        tooltip: { trigger: 'item', formatter: '{b}<br/>{c} 条（{d}%）' },
        legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { color: '#64748b', fontSize: 11 } },
        series: [
          {
            type: 'pie',
            radius: ['46%', '68%'],
            center: ['50%', '44%'],
            avoidLabelOverlap: true,
            itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
            label: { show: true, formatter: '{b}\n{c} 条', color: '#475569', fontSize: 11 },
            data: data.distribution.map((item) => ({ name: item.name, value: item.count })),
            color: ['#f87171', '#fbbf24', '#38bdf8', '#34d399', '#4f73ea']
          }
        ]
      })
    }
  }
}

function emptyOption() {
  return {
    title: {
      text: '暂无统计数据',
      left: 'center',
      top: 'middle',
      textStyle: { color: '#9ca3af', fontSize: 13, fontWeight: 'normal' }
    }
  }
}

function handleResize() {
  barChart && barChart.resize()
  pieChart && pieChart.resize()
}

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  load()
  try {
    const [classes, courses] = await Promise.all([
      listClasses(),
      store.roleId === 1 ? listMyCourses() : listCourses()
    ])
    if (!disposed) {
      classOptions.value = classes
      courseOptions.value = courses
    }
  } catch (e) {
    if (!disposed) {
      classOptions.value = []
      courseOptions.value = []
    }
  }
})

onBeforeUnmount(() => {
  disposed = true
  requestId++
  window.removeEventListener('resize', handleResize)
  barChart && barChart.dispose()
  pieChart && pieChart.dispose()
})
</script>

<style scoped>
.rank {
  display: inline-flex;
  width: 24px;
  height: 24px;
  align-items: center;
  justify-content: center;
  border-radius: 8px;
  background: #f1f5f9;
  color: #64748b;
  font-weight: 600;
  font-size: 12px;
}

.rank-1 {
  background: #fef3c7;
  color: #b45309;
}

.rank-2 {
  background: #e2e8f0;
  color: #475569;
}

.rank-3 {
  background: #ffedd5;
  color: #c2410c;
}

.el-row {
  margin-bottom: 0;
}

.el-col {
  margin-bottom: 16px;
}
</style>
