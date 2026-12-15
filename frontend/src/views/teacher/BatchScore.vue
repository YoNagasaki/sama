<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">批量批改</div>
        <div class="page-subtitle">按班级显示全部学生。成绩为 0–100 分，最多两位小数；留空不修改，按 Enter 跳到下一人。</div>
      </div>
      <el-button @click="$router.push({ path: isAdmin ? '/admin/score' : '/teacher/score', query: { course: courseName, className } })">返回{{ isAdmin ? '成绩管理' : '成绩录入' }}</el-button>
    </div>
    <div class="card" v-loading="loading">
      <div class="filters">
        <el-select :model-value="courseName" filterable placeholder="选择课程" aria-label="课程" :disabled="busy"
          @change="selectRoster($event, className)">
          <el-option v-for="c in courses" :key="c.courseId" :value="c.courseName" :label="c.courseName" />
        </el-select>
        <el-select :model-value="className" filterable placeholder="选择班级" aria-label="班级" :disabled="busy"
          @change="selectRoster(courseName, $event)">
          <el-option v-for="c in classes" :key="c" :label="c" :value="c" />
        </el-select>
        <el-button :disabled="busy || !courseName || !className" @click="selectRoster(courseName, className)">重新加载</el-button>
        <el-button :disabled="busy || !rows.length" @click="downloadTemplate">下载 Excel 模板</el-button>
        <el-button type="primary" plain :disabled="busy || !rows.length" @click="fileInput.click()">导入 Excel</el-button>
        <input ref="fileInput" type="file" hidden accept=".xlsx" @change="importExcel" />
      </div>
      <p class="hint">下载本班模板，只填写成绩列。导入 .xlsx 文件（不超过 5 MB）后，核对下方预览并点击「批量保存」才会写入系统。</p>
      <el-table :data="rows" row-key="stuNum" max-height="55vh" stripe
        :empty-text="!courseName || !className ? '请选择课程和班级' : loadFailed ? '名单加载失败，请重新加载' : '该班级暂无学生'">
        <el-table-column type="index" label="序号" width="65" />
        <el-table-column prop="stuNum" label="学号" min-width="120" />
        <el-table-column prop="stuName" label="姓名" min-width="100" />
        <el-table-column label="班级" min-width="110"><template #default>{{ className }}</template></el-table-column>
        <el-table-column label="原成绩" width="90"><template #default="{ row }">{{ formatScore(row.scoreGrade) }}</template></el-table-column>
        <el-table-column label="新成绩" width="155">
          <template #default="{ row, $index }">
            <el-input :ref="el => inputs[$index] = el" v-model="row.draft" inputmode="decimal" placeholder="未录入"
              :aria-label="`${row.stuName}的成绩`" :disabled="busy" :class="status(row)" @focus="$event.target.select()"
              @keydown.enter.prevent="inputs[$index + 1]?.focus()" />
          </template>
        </el-table-column>
        <el-table-column label="状态" width="115">
          <template #default="{ row }">
            <el-tag :type="labels[status(row)].type">{{ labels[status(row)].text }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div class="footer">
        <span>共 {{ rows.length }} 人　新增 {{ counts.add }} 人　修改 {{ counts.edit }} 人</span>
        <span v-if="counts.invalid" class="error">{{ counts.invalid }} 处异常，请输入 0–100 的数字，最多两位小数</span>
        <div class="actions">
          <el-button :disabled="busy || !dirty" @click="reset">重置修改</el-button>
          <el-button type="primary" :loading="saving" :disabled="busy || !!counts.invalid || !changes.length" @click="submit">批量保存</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { onBeforeRouteLeave, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { listCourses, listMyCourses } from '@/api/course'
import { listClasses } from '@/api/student'
import { getScoreRoster, saveBatchScores } from '@/api/score'
import { scoreNumber, formatScore } from '@/utils/format'

const route = useRoute()
const isAdmin = useUserStore().roleId === 2
const courses = ref([])
const classes = ref([])
const courseName = ref('')
const className = ref('')
const rows = ref([])
const inputs = []
const loading = ref(false)
const saving = ref(false)
const loadFailed = ref(false)
const excelBusy = ref(false)
const fileInput = ref(null)
const busy = computed(() => loading.value || saving.value || excelBusy.value)

async function downloadTemplate() {
  excelBusy.value = true
  try {
    const { downloadScores } = await import('@/utils/scoreExcel')
    const template = rows.value.map(row => ({ ...row, stuClass: className.value, courseName: courseName.value }))
    await downloadScores(template, `成绩模板-${courseName.value}-${className.value}`, true)
  } catch {
    ElMessage.error('模板下载失败，请重试')
  } finally {
    excelBusy.value = false
  }
}

async function importExcel(event) {
  const [file] = event.target.files
  event.target.value = ''
  if (!file || busy.value) return
  if (!/\.xlsx$/i.test(file.name) || file.size > 5 * 1024 * 1024) return ElMessage.error('请选择不超过 5 MB 的 .xlsx 文件')
  excelBusy.value = true
  try {
    const { readScores } = await import('@/utils/scoreExcel')
    const grades = await readScores(await file.arrayBuffer(), rows.value, courseName.value, className.value)
    if (dirty.value) {
      const ok = await ElMessageBox.confirm('文件中有分数的学生将使用导入值，其他草稿不变。继续吗？', '合并成绩')
        .then(() => true, () => false)
      if (!ok) return
    }
    for (const row of rows.value) {
      if (grades.has(row.stuNum)) row.draft = grades.get(row.stuNum)
    }
    ElMessage.success(`已预览 ${grades.size} 人的成绩，尚未保存`)
  } catch (error) {
    ElMessage.error(error.message || '导入失败，请检查模板')
  } finally {
    excelBusy.value = false
  }
}
const labels = {
  add: { text: '新录入', type: 'primary' }, edit: { text: '已修改', type: 'warning' },
  invalid: { text: '分数异常', type: 'danger' }, same: { text: '未修改', type: 'success' },
  empty: { text: '未录入', type: 'info' }, skip: { text: '保留原分', type: 'info' }
}
function status(row) {
  const text = row.draft.trim()
  const original = scoreNumber(row.scoreGrade)
  if (Number.isNaN(original)) return 'invalid'
  if (!text) return original === null ? 'empty' : 'skip'
  if (!/^\d+(\.\d{1,2})?$/.test(text) || Number(text) > 100) return 'invalid'
  if (original === null) return 'add'
  return Number(text) === original ? 'same' : 'edit'
}
const counts = computed(() => {
  const result = { add: 0, edit: 0, invalid: 0, empty: 0, same: 0, skip: 0 }
  for (const row of rows.value) result[status(row)]++
  return result
})
const changes = computed(() => rows.value.filter(row => ['add', 'edit'].includes(status(row))))
const dirty = computed(() => changes.value.length > 0 || counts.value.invalid > 0 || counts.value.skip > 0)
function restore() {
  for (const row of rows.value) row.draft = String(row.scoreGrade ?? '')
}
async function mayDiscard() {
  if (saving.value || excelBusy.value) return false
  if (!dirty.value) return true
  return ElMessageBox.confirm('未保存的修改将丢失，确定放弃吗？', '放弃修改', { type: 'warning' })
    .then(() => true, () => false)
}
async function reset() {
  if (await mayDiscard()) restore()
}
onBeforeRouteLeave(mayDiscard)
function beforeUnload(event) {
  if (dirty.value) {
    event.preventDefault()
    event.returnValue = ''
  }
}
onUnmounted(() => window.removeEventListener('beforeunload', beforeUnload))

async function selectRoster(course, clazz) {
  if (busy.value || !(await mayDiscard())) return
  courseName.value = course
  className.value = clazz
  rows.value = []
  if (!course || !clazz) return
  loading.value = true
  loadFailed.value = false
  try {
    rows.value = await getScoreRoster({ courseName: course, className: clazz })
    restore()
  } catch {
    loadFailed.value = true // 请求拦截器已展示具体错误
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (busy.value || counts.value.invalid || !changes.value.length) return
  const message = `${courseName.value} · ${className.value}：新增 ${counts.value.add} 人，修改 ${counts.value.edit} 人。确定保存吗？`
  const confirmed = await ElMessageBox.confirm(message, '批量保存', { confirmButtonText: '确认保存' }).then(() => true, () => false)
  if (!confirmed) return
  saving.value = true
  try {
    const changesToSave = changes.value.map(row => ({
      stuNum: row.stuNum, originalGrade: row.scoreGrade, scoreGrade: Number(row.draft)
    }))
    await saveBatchScores({ courseName: courseName.value, className: className.value, changes: changesToSave })
    for (const row of changes.value) row.scoreGrade = Number(row.draft)
    restore()
    ElMessage.success(`已保存 ${changesToSave.length} 人的成绩`)
  } catch {
    // 请求拦截器已提示失败，保留草稿以便核对。
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  window.addEventListener('beforeunload', beforeUnload)
  loading.value = true
  try {
    const [availableCourses, allClasses] = await Promise.all([isAdmin ? listCourses() : listMyCourses(), listClasses()])
    courses.value = availableCourses
    classes.value = allClasses
  } finally {
    loading.value = false
  }
  const course = courses.value.find(c => c.courseName === route.query.course)?.courseName
  await selectRoster(course || '', classes.value.includes(route.query.className) ? route.query.className : '')
})
</script>

<style scoped>
.filters, .footer { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; }
.hint { color: var(--el-text-color-secondary); font-size: 13px; margin: 12px 0 16px; }
.filters .el-select { width: 220px; }
.footer { margin-top: 18px; font-size: 14px; }
.actions { margin-left: auto; }
.error { color: var(--el-color-danger); }
.invalid { --el-input-border-color: var(--el-color-danger); }
.edit { --el-input-bg-color: var(--el-color-warning-light-9); }
.add { --el-input-bg-color: var(--el-color-primary-light-9); }
</style>
