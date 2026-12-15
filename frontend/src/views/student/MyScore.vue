<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">我的成绩</div>
        <div class="page-subtitle">查看本人各科成绩、平均分与及格情况</div>
      </div>
      <el-tag type="primary" effect="plain" round>{{ student.stuName || store.userName }} · {{ student.stuNum || store.userNum }}</el-tag>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="label">已修课程</div>
        <div class="value">{{ summary.total }}</div>
        <div class="hint">已录入成绩的课程数</div>
        <div class="icon" style="background: #eef2ff; color: #3b5bdb"><el-icon><Notebook /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">平均分</div>
        <div class="value">{{ fixed(summary.avgScore) }}</div>
        <div class="hint">各科成绩平均值</div>
        <div class="icon" style="background: #ecfdf5; color: #10b981"><el-icon><TrendCharts /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">及格率</div>
        <div class="value">{{ fixed(summary.passRate, 1) }}%</div>
        <div class="hint">成绩 ≥ 60 分的课程占比</div>
        <div class="icon" style="background: #fff7ed; color: #f59e0b"><el-icon><CircleCheck /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">最高分</div>
        <div class="value">{{ fixed(summary.maxScore, 1) }}</div>
        <div class="hint">最低分 {{ fixed(summary.minScore, 1) }}</div>
        <div class="icon" style="background: #f0f9ff; color: #0ea5e9"><el-icon><Top /></el-icon></div>
      </div>
    </div>

    <div class="chart-card">
      <div class="chart-title">各课程成绩</div>
      <div ref="chartRef" class="chart"></div>
    </div>

    <div class="card table-card">
      <div class="table-toolbar">
        <span class="chart-title">成绩单</span>
        <span class="tip">红色为不及格课程，绿色为优秀（≥90 分）</span>
        <el-select v-model="sortMode" aria-label="成绩排序" style="width: 170px">
          <el-option label="默认顺序" value="default" />
          <el-option label="成绩从高到低" value="desc" />
          <el-option label="成绩从低到高" value="asc" />
          <el-option label="按课程名称" value="course" />
        </el-select>
      </div>
      <el-table v-loading="loading" :data="sortedScores" stripe>
        <el-table-column prop="courseName" label="课程" min-width="200" />
        <el-table-column label="成绩" width="140">
          <template #default="{ row }">
            <span class="score" :class="scoreClass(row.scoreGrade)">{{ formatScore(row.scoreGrade) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="等级" width="120">
          <template #default="{ row }">
            <el-tag :type="scoreTagType(row.scoreGrade)" effect="plain" round>{{ scoreLevel(row.scoreGrade) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="major" label="专业" min-width="170" />
        <el-table-column prop="stuClass" label="班级" min-width="120" />
        <el-table-column label="最后更新时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.updateTime) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && scores.length === 0" description="暂无成绩记录，请等待教师录入" />
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { getMyScores } from '@/api/score'
import { getMyStudent } from '@/api/student'
import { useUserStore } from '@/stores/user'
import { formatDateTime, scoreNumber, formatScore, scoreLevel, scoreTagType, fixed } from '@/utils/format'

const store = useUserStore()
const loading = ref(false)
const scores = ref([])
const sortMode = ref('default')
const student = ref({})
const chartRef = ref(null)
let chart = null

const summary = reactive({ total: 0, avgScore: 0, maxScore: 0, minScore: 0, passRate: 0 })

const sortedScores = computed(() => {
  const list = [...scores.value]
  if (sortMode.value === 'default') return list
  const byCourse = (a, b) => String(a.courseName ?? '').localeCompare(String(b.courseName ?? ''), 'zh-CN')
  if (sortMode.value === 'course') return list.sort(byCourse)
  const direction = sortMode.value === 'desc' ? -1 : 1
  return list.sort((a, b) => {
    const left = scoreNumber(a.scoreGrade)
    const right = scoreNumber(b.scoreGrade)
    const leftValid = left !== null && !Number.isNaN(left)
    const rightValid = right !== null && !Number.isNaN(right)
    if (leftValid !== rightValid) return leftValid ? -1 : 1
    if (!leftValid) return byCourse(a, b)
    return direction * (left - right) || byCourse(a, b)
  })
})

watch(sortMode, renderChart, { flush: 'post' })

function scoreClass(score) {
  const value = scoreNumber(score)
  if (value === null || Number.isNaN(value)) return ''
  if (value >= 90) return 'excellent'
  if (value < 60) return 'failed'
  return ''
}

function renderChart() {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  if (!sortedScores.value.length) {
    chart.clear()
    chart.setOption({
      title: {
        text: '暂无成绩数据',
        left: 'center',
        top: 'middle',
        textStyle: { color: '#9ca3af', fontSize: 13, fontWeight: 'normal' }
      }
    })
    return
  }
  chart.clear()
  chart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 44, right: 24, top: 30, bottom: 88 },
    xAxis: {
      type: 'category',
      data: sortedScores.value.map((item) => item.courseName),
      axisLabel: {
        interval: 0,
        rotate: 18,
        color: '#64748b',
        fontSize: 11
      },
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
        type: 'bar',
        barMaxWidth: 42,
        data: sortedScores.value.map((item) => {
          const value = scoreNumber(item.scoreGrade)
          return value === null || Number.isNaN(value) ? null : value
        }),
        itemStyle: {
          borderRadius: [8, 8, 0, 0],
          color: (params) => {
            const value = scoreNumber(params.value)
            if (value === null || Number.isNaN(value)) return '#9ca3af'
            if (value >= 90) return '#34d399'
            if (value < 60) return '#f87171'
            return '#4f73ea'
          }
        },
        label: { show: true, position: 'top', color: '#475569', fontSize: 11 },
        markLine: {
          silent: true,
          symbol: 'none',
          data: [{ yAxis: 60, lineStyle: { color: '#f59e0b', type: 'dashed' }, label: { formatter: '及格线 60', color: '#b45309', fontSize: 11 } }]
        }
      }
    ]
  })
}

function handleResize() {
  chart && chart.resize()
}

onMounted(async () => {
  loading.value = true
  try {
    const data = await getMyScores()
    scores.value = data.list
    Object.assign(summary, data.summary)
    try {
      student.value = await getMyStudent()
    } catch (e) {
      student.value = {}
    }
    await nextTick()
    renderChart()
    window.addEventListener('resize', handleResize)
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chart && chart.dispose()
})
</script>

<style scoped>
.score {
  font-weight: 700;
  font-size: 15px;
  color: #334155;
}

.score.excellent {
  color: #16a34a;
}

.score.failed {
  color: #dc2626;
}
</style>
