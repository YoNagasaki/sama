<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">学生管理</div>
        <div class="page-subtitle">维护学生学籍信息，新增学生时自动创建登录账号（初始密码 123456）</div>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>新增学生
      </el-button>
    </div>

    <div class="card search-card">
      <el-input v-model="query.stuNum" placeholder="学号" clearable style="width: 150px" @keyup.enter="search" />
      <el-input v-model="query.name" placeholder="姓名" clearable style="width: 150px" @keyup.enter="search" />
      <el-input v-model="query.className" placeholder="班级" clearable style="width: 150px" @keyup.enter="search" />
      <el-input v-model="query.major" placeholder="专业" clearable style="width: 150px" @keyup.enter="search" />
      <el-button type="primary" @click="search"><el-icon><Search /></el-icon>查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
      <span class="tip" style="margin-left: auto">共 {{ total }} 名学生</span>
    </div>

    <div class="card table-card">
      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="stuNum" label="学号" min-width="120" />
        <el-table-column prop="stuName" label="姓名" min-width="100" />
        <el-table-column prop="stuSex" label="性别" width="80" />
        <el-table-column prop="stuAge" label="年龄" width="80" />
        <el-table-column prop="stuClass" label="班级" min-width="110" />
        <el-table-column prop="major" label="专业" min-width="170" />
        <el-table-column prop="department" label="院系" min-width="110" />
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

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑学生' : '新增学生'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="学号" prop="stuNum">
              <el-input v-model="form.stuNum" :disabled="editing" placeholder="请输入学号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名" prop="stuName">
              <el-input v-model="form.stuName" placeholder="请输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别" prop="stuSex">
              <el-select v-model="form.stuSex" style="width: 100%">
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
                <el-option label="未填写" value="未填写" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年龄" prop="stuAge">
              <el-input-number v-model="form.stuAge" :min="1" :max="119" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="班级" prop="stuClass">
              <el-input v-model="form.stuClass" placeholder="如：计科1701" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="专业" prop="major">
              <el-input v-model="form.major" placeholder="如：计算机" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="院系" prop="department">
              <el-input v-model="form.department" placeholder="如：智慧广电学院" />
            </el-form-item>
          </el-col>
        </el-row>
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
import { pageStudents, createStudent, updateStudent, deleteStudent } from '@/api/student'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref(null)
const formRef = ref(null)
let requestId = 0

const query = reactive({ page: 1, size: 10, stuNum: '', name: '', className: '', major: '' })

const form = reactive({
  stuNum: '',
  stuName: '',
  stuSex: '男',
  stuAge: 20,
  stuClass: '',
  major: '',
  department: '智慧广电学院'
})

const rules = {
  stuNum: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9]{4,20}$/, message: '学号需为 4-20 位字母或数字', trigger: 'blur' }
  ],
  stuName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  stuSex: [{ required: true, message: '请选择性别', trigger: 'change' }],
  stuAge: [{ required: true, message: '请输入年龄', trigger: 'change' }]
}

async function load() {
  const currentId = ++requestId
  loading.value = true
  try {
    const data = await pageStudents({ ...query })
    if (currentId === requestId) {
      rows.value = data.records
      total.value = data.total
    }
  } catch (e) {
    // 错误提示已由请求拦截器处理，仍可继续查询
  } finally {
    if (currentId === requestId) loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function resetQuery() {
  Object.assign(query, { page: 1, stuNum: '', name: '', className: '', major: '' })
  load()
}

function handleSizeChange() {
  query.page = 1
  load()
}

function openCreate() {
  editing.value = false
  editingId.value = null
  Object.assign(form, { stuNum: '', stuName: '', stuSex: '男', stuAge: 20, stuClass: '', major: '', department: '智慧广电学院' })
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = true
  editingId.value = row.stuId
  Object.assign(form, {
    stuNum: row.stuNum,
    stuName: row.stuName,
    stuSex: row.stuSex,
    stuAge: row.stuAge,
    stuClass: row.stuClass,
    major: row.major,
    department: row.department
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
      await updateStudent(editingId.value, { ...form })
      ElMessage.success('学生信息已更新')
    } else {
      await createStudent({ ...form })
      ElMessage.success('学生添加成功，登录账号已同步创建')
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
    await ElMessageBox.confirm(`确定删除学生「${row.stuNum} · ${row.stuName}」吗？`, '删除学生', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteStudent(row.stuId)
  ElMessage.success('学生已删除')
  if (rows.value.length === 1 && query.page > 1) query.page--
  load()
}

onMounted(load)
</script>
