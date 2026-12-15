<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">教师管理</div>
        <div class="page-subtitle">维护教师档案与所任课程，新建教师账号的登录名和初始密码均为工号，请提醒教师首次登录后修改密码</div>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>新增教师
      </el-button>
    </div>

    <div class="card search-card">
      <el-input v-model="query.teaNum" placeholder="工号" clearable style="width: 150px" @keyup.enter="search" />
      <el-input v-model="query.name" placeholder="姓名" clearable style="width: 150px" @keyup.enter="search" />
      <el-input v-model="query.teaCourse" placeholder="所任课程" clearable style="width: 180px" @keyup.enter="search" />
      <el-button type="primary" @click="search"><el-icon><Search /></el-icon>查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
      <span class="tip" style="margin-left: auto">共 {{ total }} 名教师</span>
    </div>

    <div class="card table-card">
      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="teaNum" label="工号" min-width="110" />
        <el-table-column prop="teaName" label="姓名" min-width="100" />
        <el-table-column prop="teaSex" label="性别" width="80" />
        <el-table-column prop="teaAge" label="年龄" width="80" />
        <el-table-column prop="teaCourse" label="所任课程" min-width="160" />
        <el-table-column prop="major" label="专业" min-width="160" />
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

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑教师' : '新增教师'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="工号" prop="teaNum">
              <el-input v-model="form.teaNum" :disabled="editing" placeholder="请输入工号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名" prop="teaName">
              <el-input v-model="form.teaName" placeholder="请输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别" prop="teaSex">
              <el-select v-model="form.teaSex" style="width: 100%">
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年龄" prop="teaAge">
              <el-input-number v-model="form.teaAge" :min="1" :max="119" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="所任课程" prop="teaCourse">
              <el-input v-model="form.teaCourse" placeholder="如：java入门基础" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="专业" prop="major">
              <el-input v-model="form.major" placeholder="如：计算机" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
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
import { pageTeachers, createTeacher, updateTeacher, deleteTeacher } from '@/api/teacher'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const query = reactive({ page: 1, size: 10, name: '', teaCourse: '', teaNum: '' })

const form = reactive({
  teaNum: '',
  teaName: '',
  teaSex: '男',
  teaAge: 30,
  teaCourse: '',
  major: '计算机',
  department: '智慧广电学院'
})

const rules = {
  teaNum: [
    { required: true, message: '请输入工号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9]{4,20}$/, message: '工号需为 4-20 位字母或数字', trigger: 'blur' }
  ],
  teaName: [
    { required: true, whitespace: true, message: '请输入教师姓名', trigger: 'blur' },
    { max: 30, message: '姓名长度不能超过 30 个字符', trigger: 'blur' }
  ],
  teaSex: [{ required: true, type: 'enum', enum: ['男', '女'], message: '请选择性别', trigger: 'change' }],
  teaAge: [
    { required: true, type: 'number', message: '请输入年龄', trigger: 'change' },
    { type: 'integer', min: 1, max: 119, message: '年龄需在 1-119 之间', trigger: 'change' }
  ],
  teaCourse: [{ max: 50, message: '所任课程长度不能超过 50 个字符', trigger: 'blur' }],
  major: [{ max: 30, message: '专业长度不能超过 30 个字符', trigger: 'blur' }],
  department: [{ max: 30, message: '院系长度不能超过 30 个字符', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const data = await pageTeachers({ ...query })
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
  Object.assign(query, { page: 1, name: '', teaCourse: '', teaNum: '' })
  load()
}

function handleSizeChange() {
  query.page = 1
  load()
}

function openCreate() {
  editing.value = false
  editingId.value = null
  Object.assign(form, { teaNum: '', teaName: '', teaSex: '男', teaAge: 30, teaCourse: '', major: '计算机', department: '智慧广电学院' })
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = true
  editingId.value = row.teaId
  Object.assign(form, {
    teaNum: row.teaNum,
    teaName: row.teaName,
    teaSex: row.teaSex,
    teaAge: row.teaAge,
    teaCourse: row.teaCourse,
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
      await updateTeacher(editingId.value, { ...form })
      ElMessage.success('教师信息已更新')
    } else {
      await createTeacher({ ...form })
      ElMessage.success('教师添加成功，登录账号已同步创建')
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
    await ElMessageBox.confirm(`确定删除教师「${row.teaNum} · ${row.teaName}」吗？`, '删除教师', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteTeacher(row.teaId)
  ElMessage.success('教师已删除')
  if (rows.value.length === 1 && query.page > 1) query.page--
  load()
}

onMounted(load)
</script>
