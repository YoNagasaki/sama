<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">我的课程</div>
        <div class="page-subtitle">查看本人所授课程，进入课程后可录入与查询学生成绩</div>
      </div>
      <el-tag type="primary" effect="plain" round>共 {{ courses.length }} 门课程</el-tag>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="label">所授课程</div>
        <div class="value">{{ courses.length }}</div>
        <div class="hint">当前教师负责的课程总数</div>
        <div class="icon" style="background: #eef2ff; color: #3b5bdb"><el-icon><Reading /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">总学分</div>
        <div class="value">{{ totalCredit }}</div>
        <div class="hint">所授课程学分合计</div>
        <div class="icon" style="background: #ecfdf5; color: #10b981"><el-icon><Medal /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">总学时</div>
        <div class="value">{{ totalHours }}</div>
        <div class="hint">所授课程学时合计</div>
        <div class="icon" style="background: #fff7ed; color: #f59e0b"><el-icon><Clock /></el-icon></div>
      </div>
      <div class="stat-card">
        <div class="label">教师</div>
        <div class="value name">{{ store.userName }}</div>
        <div class="hint">{{ store.userNum }}</div>
        <div class="icon" style="background: #f0f9ff; color: #0ea5e9"><el-icon><Avatar /></el-icon></div>
      </div>
    </div>

    <div class="course-filter">
      <el-input v-model="keyword" clearable placeholder="输入课程名称搜索" class="search-input" />
      <el-select v-model="sortOrder" aria-label="课程排序" class="sort-select">
        <el-option label="默认顺序" value="default" />
        <el-option label="课程名称升序" value="nameAsc" />
        <el-option label="课程名称降序" value="nameDesc" />
        <el-option label="学分升序" value="creditAsc" />
        <el-option label="学分降序" value="creditDesc" />
        <el-option label="日期升序" value="dateAsc" />
        <el-option label="日期降序" value="dateDesc" />
      </el-select>
      <span>匹配 {{ filteredCourses.length }} 门课程</span>
    </div>

    <div v-loading="loading" class="course-grid">
      <div v-for="course in displayCourses" :key="course.courseId" class="course-card">
        <div class="course-cover">
          <span class="course-code">{{ course.courseName.slice(0, 2) }}</span>
          <el-tag effect="dark" size="small" round>{{ course.courseCredit }} 学分</el-tag>
        </div>
        <div class="course-body">
          <h3 class="course-name">{{ course.courseName }}</h3>
          <div class="course-meta">
            <span><el-icon><Clock /></el-icon>{{ course.courseHours }} 学时</span>
            <span><el-icon><User /></el-icon>{{ course.courseTeacher }}</span>
            <span><el-icon><Calendar /></el-icon>{{ formatDate(course.courseDate) }}</span>
          </div>
          <div class="course-actions">
            <el-button type="primary" plain @click="enterScore(course)">
              <el-icon><EditPen /></el-icon>录入成绩
            </el-button>
            <el-button type="primary" @click="router.push({ path: '/teacher/score/batch', query: { course: course.courseName } })">批量批改</el-button>
            <el-button @click="enterScore(course)">查看成绩</el-button>
          </div>
        </div>
      </div>

      <el-empty v-if="!loading && courses.length === 0" description="暂无授课课程，请联系管理员分配课程" class="empty-block" />
      <el-empty v-else-if="!loading && filteredCourses.length === 0" description="没有匹配的课程" class="empty-block" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listMyCourses } from '@/api/course'
import { useUserStore } from '@/stores/user'
import { formatDate } from '@/utils/format'

const router = useRouter()
const store = useUserStore()
const loading = ref(false)
const courses = ref([])
const keyword = ref('')
const sortOrder = ref('default')

const filteredCourses = computed(() => {
  const search = keyword.value.trim().toLowerCase()
  return search ? courses.value.filter(course => course.courseName.toLowerCase().includes(search)) : [...courses.value]
})

function dateValue(value) {
  const date = String(value ?? '').slice(0, 10)
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) return null
  const time = new Date(`${date}T00:00:00Z`)
  return Number.isNaN(time.getTime()) || time.toISOString().slice(0, 10) !== date ? null : time.getTime()
}

function compareNumbers(left, right, direction) {
  if (left === null) return right === null ? 0 : 1
  if (right === null) return -1
  return (left - right) * direction
}

const displayCourses = computed(() => {
  const result = filteredCourses.value.map((course, index) => ({ course, index }))
  if (sortOrder.value === 'default') return result.map(item => item.course)
  const direction = sortOrder.value.endsWith('Desc') ? -1 : 1
  result.sort((a, b) => {
    const nameOrder = a.course.courseName.localeCompare(b.course.courseName, 'zh-CN')
    let order = 0
    if (sortOrder.value.startsWith('name')) order = nameOrder * direction
    if (sortOrder.value.startsWith('credit')) {
      const credit = course => {
        const value = Number(course.courseCredit)
        return course.courseCredit == null || !Number.isFinite(value) ? null : value
      }
      order = compareNumbers(credit(a.course), credit(b.course), direction)
    }
    if (sortOrder.value.startsWith('date')) order = compareNumbers(dateValue(a.course.courseDate), dateValue(b.course.courseDate), direction)
    return order || nameOrder || a.index - b.index
  })
  return result.map(item => item.course)
})

const totalCredit = computed(() => courses.value.reduce((sum, item) => sum + (item.courseCredit || 0), 0))
const totalHours = computed(() => courses.value.reduce((sum, item) => sum + (item.courseHours || 0), 0))

function enterScore(course) {
  router.push({ path: '/teacher/score', query: { course: course.courseName } })
}

onMounted(async () => {
  loading.value = true
  try {
    courses.value = await listMyCourses()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.course-filter {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
  color: #64748b;
  font-size: 13px;
}

.search-input { max-width: 320px; }
.sort-select { width: 160px; }

.stat-card .value.name {
  font-size: 22px;
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 16px;
  min-height: 120px;
}

.course-card {
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04), 0 10px 28px rgba(16, 24, 40, 0.06);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.course-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 16px 36px rgba(30, 64, 175, 0.12);
}

.course-cover {
  height: 92px;
  padding: 16px 18px;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  background: linear-gradient(120deg, #22357a 0%, #3b5bdb 60%, #5b7cf0 100%);
}

.course-code {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.28);
  color: #fff;
  font-weight: 700;
  font-size: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.course-body {
  padding: 16px 18px 18px;
}

.course-name {
  font-size: 17px;
  font-weight: 700;
  color: #111827;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.course-meta {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  font-size: 12px;
  color: #64748b;
}

.course-meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.course-actions {
  margin-top: 16px;
  display: flex;
  gap: 10px;
}

.course-actions .el-button {
  flex: 1;
  padding-inline: 6px;
  margin-left: 0;
}

.empty-block {
  grid-column: 1 / -1;
  background: #fff;
  border-radius: 14px;
}
</style>
