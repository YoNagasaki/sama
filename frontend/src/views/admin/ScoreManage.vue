<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">{{ isTeacher ? '成绩录入' : '成绩管理' }}</div>
        <div class="page-subtitle">
          {{ isTeacher ? '仅可查看与录入本人所授课程的学生成绩，成绩范围 0-100' : '支持按学号、姓名、班级、课程与分数区间组合查询，可录入、修改与删除成绩' }}
        </div>
      </div>
      <div>
        <el-button type="success" plain :loading="exporting" @click="exportExcel">导出 Excel</el-button>
        <el-button type="primary" plain
          @click="$router.push({ path: isTeacher ? '/teacher/score/batch' : '/admin/score/batch', query: { course: query.courseName, className: query.className } })">
          批量批改 / 导入 Excel
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>{{ isTeacher ? '录入成绩' : '新增成绩' }}
        </el-button>
      </div>
    </div>

    <div class="card">
      <div class="search-card">
        <el-input v-model="query.keyword" placeholder="学号 / 姓名 / 课程 模糊搜索" clearable style="width: 230px" @keyup.enter="search" />
        <el-select v-model="query.className" placeholder="全部班级" clearable style="width: 140px">
          <el-option v-for="item in classOptions" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-model="query.courseName" placeholder="全部课程" clearable style="width: 180px">
          <el-option v-for="item in courseOptions" :key="item.courseId" :label="item.courseName" :value="item.courseName" />
        </el-select>
        <el-input
          v-model="query.minScore"
          placeholder="最低分"
          style="width: 100px"
        />
        <span class="range-split">-</span>
        <el-input
          v-model="query.maxScore"
          placeholder="最高分"
          style="width: 100px"
        />
        <el-button type="primary" @click="search"><el-icon><Search /></el-icon>查询</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </div>
    </div>

    <div class="card table-card">
      <div class="table-toolbar">
        <span class="tip">共 {{ total }} 条成绩记录</span>
        <span v-if="isTeacher" class="tip">教师视角：仅显示本人所授课程</span>
      </div>
      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="stuNum" label="学号" min-width="110" />
        <el-table-column prop="stuName" label="姓名" min-width="100" />
        <el-table-column prop="stuClass" label="班级" min-width="110" />
        <el-table-column prop="major" label="专业" min-width="170" />
        <el-table-column prop="courseName" label="课程" min-width="170" />
        <el-table-column label="成绩" width="150">
          <template #default="{ row }">
            <span class="score-value" :class="scoreClass(row.scoreGrade)">{{ formatScore(row.scoreGrade) }}</span>
            <el-tag size="small" effect="plain" :type="scoreTagType(row.scoreGrade)" class="level-tag">
              {{ scoreLevel(row.scoreGrade) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后修改时间" width="180">
          <template #default="{ row }">{{ formatDateTime(row.updateTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">修改</el-button>
            <el-button v-if="!isTeacher" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          background
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="load"
          @size-change="handleSizeChange"
        />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '修改成绩' : '录入成绩'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="学生" prop="stuNum">
          <el-select
            v-model="form.stuNum"
            filterable
            :disabled="editing"
            placeholder="按学号或姓名搜索学生"
            style="width: 100%"
            @visible-change="handleStudentVisible"
          >
            <el-option
              v-for="student in studentOptions"
              :key="student.stuId"
              :label="`${student.stuNum}  ${student.stuName} · ${student.stuClass || '未分班'}`"
              :value="student.stuNum"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="课程" prop="courseName">
          <el-select v-model="form.courseName" :disabled="editing" placeholder="请选择课程" style="width: 100%">
            <el-option
              v-for="course in courseOptions"
              :key="course.courseId"
              :label="`${course.courseName} · ${course.courseTeacher}`"
              :value="course.courseName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="成绩" prop="scoreGrade">
          <el-input v-model="form.scoreGrade" inputmode="decimal" placeholder="0-100，最多两位小数" />
          <div class="form-tip">成绩范围 0-100，最多两位小数，及格线 60 分</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { pageScores, createScore, updateScore, deleteScore } from '@/api/score'
import { listCourses, listMyCourses } from '@/api/course'
import { listClasses, listStudents } from '@/api/student'
import { formatDateTime, scoreNumber, formatScore, scoreLevel, scoreTagType } from '@/utils/format'

const route = useRoute()
const store = useUserStore()
const isTeacher = computed(() => store.roleId === 1)

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const classOptions = ref([])
const courseOptions = ref([])
const studentOptions = ref([])
const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  className: route.query.className ? String(route.query.className) : '',
  courseName: route.query.course ? String(route.query.course) : '',
  minScore: null,
  maxScore: null
})

const form = reactive({
  stuNum: '',
  courseName: '',
  scoreGrade: null
})

function validateScore(rule, value, callback) {
  const text = String(value ?? '').trim()
  if (!text) return callback(new Error('请输入成绩'))
  if (!/^\d+(\.\d{1,2})?$/.test(text) || Number(text) > 100) {
    return callback(new Error('成绩需在 0-100 之间，最多两位小数'))
  }
  callback()
}

const rules = {
  stuNum: [{ required: true, message: '请选择学生', trigger: 'change' }],
  courseName: [{ required: true, message: '请选择课程', trigger: 'change' }],
  scoreGrade: [{ validator: validateScore, trigger: 'blur' }]
}

function scoreClass(score) {
  const value = scoreNumber(score)
  if (value === null || Number.isNaN(value)) return ''
  if (value >= 90) return 'excellent'
  if (value < 60) return 'failed'
  return ''
}

const exporting = ref(false)
async function exportExcel() {
  const filters = scoreFilters()
  if (!filters) return
  exporting.value = true
  try {
    const { collectScores, downloadScores } = await import('@/utils/scoreExcel')
    const records = await collectScores(pageScores, filters)
    if (!records.length) return ElMessage.info('当前筛选条件下没有可导出的成绩')
    await downloadScores(records, ['学生成绩', filters.courseName, filters.className].filter(Boolean).join('-'))
    ElMessage.success(`已导出全部匹配成绩，共 ${records.length} 条`)
  } catch (error) {
    ElMessage.error(error.message || '成绩导出失败')
  } finally {
    exporting.value = false
  }
}

function scoreFilters() {
  const filters = { ...query }
  for (const [key, label] of [['minScore', '最低分'], ['maxScore', '最高分']]) {
    const raw = filters[key]
    if (raw == null || (typeof raw === 'string' && !raw.trim())) {
      filters[key] = null
      continue
    }
    if ((typeof raw !== 'number' && typeof raw !== 'string') ||
        (typeof raw === 'string' && !/^\d+(\.\d+)?$/.test(raw.trim()))) {
      ElMessage.warning(`${label}须为 0-100 之间的有效数字`)
      return null
    }
    const value = Number(raw)
    if (!Number.isFinite(value) || value < 0 || value > 100) {
      ElMessage.warning(`${label}须为 0-100 之间的有效数字`)
      return null
    }
    filters[key] = value
  }
  if (filters.minScore !== null && filters.maxScore !== null && filters.minScore > filters.maxScore) {
    ElMessage.warning('最低分不能高于最高分')
    return null
  }
  return filters
}

async function load() {
  const filters = scoreFilters()
  if (!filters) return
  loading.value = true
  try {
    const data = await pageScores(filters)
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  if (!scoreFilters()) return
  query.page = 1
  load()
}

function resetQuery() {
  Object.assign(query, {
    page: 1,
    keyword: '',
    className: '',
    courseName: '',
    minScore: null,
    maxScore: null
  })
  load()
}

function handleSizeChange() {
  query.page = 1
  load()
}

function openCreate() {
  editing.value = false
  editingId.value = null
  Object.assign(form, { stuNum: '', courseName: query.courseName || '', scoreGrade: null })
  dialogVisible.value = true
  loadStudents()
}

function openEdit(row) {
  editing.value = true
  editingId.value = row.scoreId
  Object.assign(form, { stuNum: row.stuNum, courseName: row.courseName, scoreGrade: String(row.scoreGrade ?? '') })
  dialogVisible.value = true
}

async function loadStudents() {
  if (studentOptions.value.length) return
  try {
    studentOptions.value = await listStudents()
  } catch (e) {
    studentOptions.value = []
  }
}

function handleStudentVisible(visible) {
  if (visible) loadStudents()
}

async function submit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    if (editing.value) {
      await updateScore(editingId.value, { scoreGrade: String(form.scoreGrade).trim() })
      ElMessage.success('成绩已修改')
    } else {
      await createScore({ ...form, scoreGrade: String(form.scoreGrade).trim() })
      ElMessage.success('成绩录入成功')
    }
    dialogVisible.value = false
    load()
  } catch (e) {
    // 提示已处理
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.stuName} · ${row.courseName} · ${formatScore(row.scoreGrade)}」这条成绩吗？`, '删除成绩', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteScore(row.scoreId)
  ElMessage.success('成绩已删除')
  if (rows.value.length === 1 && query.page > 1) query.page--
  load()
}

onMounted(async () => {
  load()
  try {
    const [courses, classes] = await Promise.all([
      isTeacher.value ? listMyCourses() : listCourses(),
      listClasses()
    ])
    courseOptions.value = courses
    classOptions.value = classes
  } catch (e) {
    courseOptions.value = []
    classOptions.value = []
  }
})
</script>

<style scoped>
.range-split {
  color: #94a3b8;
}

.score-value {
  font-weight: 700;
  font-size: 15px;
  color: #334155;
  margin-right: 8px;
  font-variant-numeric: tabular-nums;
}

.score-value.excellent {
  color: #16a34a;
}

.score-value.failed {
  color: #dc2626;
}

.level-tag {
  border-radius: 6px;
}

.form-tip {
  margin-top: 6px;
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.5;
}
</style>
