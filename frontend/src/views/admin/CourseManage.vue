<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">课程管理</div>
        <div class="page-subtitle">维护课程名称、学分、学时与任课教师，课程将作为成绩录入的依据</div>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>新增课程
      </el-button>
    </div>

    <div class="card search-card">
      <el-input v-model="query.courseName" placeholder="课程名称" clearable style="width: 200px" @keyup.enter="search" />
      <el-input v-model="query.teacher" placeholder="任课教师" clearable style="width: 180px" @keyup.enter="search" />
      <el-button type="primary" @click="search"><el-icon><Search /></el-icon>查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
      <span class="tip" style="margin-left: auto">共 {{ total }} 门课程</span>
    </div>

    <div class="card table-card">
      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="courseId" label="编号" width="80" />
        <el-table-column prop="courseName" label="课程名称" min-width="200" />
        <el-table-column prop="courseCredit" label="学分" width="90" />
        <el-table-column prop="courseHours" label="学时" width="90" />
        <el-table-column prop="courseTeacher" label="任课教师" min-width="130" />
        <el-table-column label="开课时间" width="130">
          <template #default="{ row }">{{ formatDate(row.courseDate) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑课程' : '新增课程'" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="课程名称" prop="courseName">
          <el-input v-model="form.courseName" placeholder="请输入课程名称" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="学分" prop="courseCredit">
              <el-input-number v-model="form.courseCredit" :min="1" :max="20" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学时" prop="courseHours">
              <el-input-number v-model="form.courseHours" :min="1" :max="500" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="任课教师" prop="courseTeacher">
          <el-select
            v-model="form.courseTeacher"
            filterable
            allow-create
            default-first-option
            placeholder="请选择或输入任课教师"
            style="width: 100%"
          >
            <el-option v-for="teacher in teacherOptions" :key="teacher.teaId" :label="teacher.teaName" :value="teacher.teaName" />
          </el-select>
        </el-form-item>
        <el-form-item label="开课时间" prop="courseDate">
          <el-date-picker
            v-model="form.courseDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="请选择开课时间"
            style="width: 100%"
          />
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageCourses, createCourse, updateCourse, deleteCourse } from '@/api/course'
import { listTeachers } from '@/api/teacher'
import { formatDate, localDate } from '@/utils/format'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref(null)
const formRef = ref(null)
const teacherOptions = ref([])

const query = reactive({ page: 1, size: 10, courseName: '', teacher: '' })

const form = reactive({
  courseName: '',
  courseCredit: 3,
  courseHours: 60,
  courseTeacher: '',
  courseDate: ''
})

function validateCourseDate(rule, value, callback) {
  if (!value) return callback(new Error('请选择开课时间'))
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return callback(new Error('开课日期格式不正确'))
  const date = new Date(`${value}T00:00:00`)
  if (Number.isNaN(date.getTime()) || localDate(date) !== value) {
    return callback(new Error('开课日期不正确'))
  }
  callback()
}

const rules = {
  courseName: [
    { required: true, whitespace: true, message: '请输入课程名称', trigger: 'blur' },
    { max: 50, message: '课程名称不能超过 50 个字符', trigger: 'blur' }
  ],
  courseCredit: [
    { required: true, type: 'number', message: '请输入学分', trigger: 'change' },
    { type: 'integer', min: 1, max: 20, message: '学分需在 1-20 之间', trigger: 'change' }
  ],
  courseHours: [
    { required: true, type: 'number', message: '请输入学时', trigger: 'change' },
    { type: 'integer', min: 1, max: 500, message: '学时需在 1-500 之间', trigger: 'change' }
  ],
  courseTeacher: [
    { required: true, whitespace: true, message: '请输入任课教师', trigger: 'change' },
    { max: 30, message: '任课教师不能超过 30 个字符', trigger: 'change' }
  ],
  courseDate: [{ validator: validateCourseDate, trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    const data = await pageCourses({ ...query })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function resetQuery() {
  Object.assign(query, { page: 1, courseName: '', teacher: '' })
  load()
}

function handleSizeChange() {
  query.page = 1
  load()
}

function openCreate() {
  editing.value = false
  editingId.value = null
  const today = localDate()
  Object.assign(form, { courseName: '', courseCredit: 3, courseHours: 60, courseTeacher: '', courseDate: today })
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = true
  editingId.value = row.courseId
  Object.assign(form, {
    courseName: row.courseName,
    courseCredit: row.courseCredit,
    courseHours: row.courseHours,
    courseTeacher: row.courseTeacher,
    courseDate: formatDate(row.courseDate)
  })
  dialogVisible.value = true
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
      await updateCourse(editingId.value, { ...form })
      ElMessage.success('课程信息已更新')
    } else {
      await createCourse({ ...form })
      ElMessage.success('课程添加成功')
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
    await ElMessageBox.confirm(`确定删除课程「${row.courseName}」吗？`, '删除课程', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteCourse(row.courseId)
  ElMessage.success('课程已删除')
  if (rows.value.length === 1 && query.page > 1) query.page--
  load()
}

onMounted(async () => {
  load()
  try {
    teacherOptions.value = await listTeachers()
  } catch (e) {
    teacherOptions.value = []
  }
})
</script>
