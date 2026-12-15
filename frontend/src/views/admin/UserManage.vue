<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">用户管理</div>
        <div class="page-subtitle">维护系统登录账号、角色分配与启用状态，账号密码采用 BCrypt 加密存储</div>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>新增用户
      </el-button>
    </div>

    <div class="card search-card">
      <el-input
        v-model="query.keyword"
        placeholder="账号 / 姓名 / 手机号"
        clearable
        style="width: 240px"
        @keyup.enter="search"
      />
      <el-select v-model="query.roleId" placeholder="全部角色" clearable style="width: 150px" @change="search">
        <el-option v-for="role in roles" :key="role.roleId" :label="role.roleName" :value="role.roleId" />
      </el-select>
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 150px" @change="search">
        <el-option label="正常启用" :value="1" />
        <el-option label="已禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="search"><el-icon><Search /></el-icon>查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
      <span class="tip" style="margin-left: auto">共 {{ total }} 个账号</span>
    </div>

    <div class="card table-card">
      <el-table v-loading="loading" :data="rows" stripe>
        <el-table-column prop="userNum" label="登录账号" min-width="130" />
        <el-table-column prop="userName" label="姓名" min-width="110" />
        <el-table-column prop="phone" label="手机号" min-width="140" />
        <el-table-column label="角色" width="120">
          <template #default="{ row }">
            <el-tag :type="roleTagType(row.roleId)" effect="light" round>{{ row.roleName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain" round>
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="userId" label="编号" width="80" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="handleReset(row)">重置密码</el-button>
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

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑用户' : '新增用户'" width="480px" destroy-on-close>
      <el-alert
        v-if="!editing"
        title="新增账号的初始密码为 123456，可登录后在个人中心修改"
        type="info"
        :closable="false"
        show-icon
        style="margin-bottom: 16px"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="登录账号" prop="userNum">
          <el-input v-model="form.userNum" :disabled="editing" placeholder="学号 / 工号 / 自定义账号" />
        </el-form-item>
        <el-form-item label="姓名" prop="userName">
          <el-input v-model="form.userName" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" maxlength="11" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="角色" prop="roleId">
          <el-select v-model="form.roleId" style="width: 100%">
            <el-option v-for="role in roles" :key="role.roleId" :label="role.roleName" :value="role.roleId" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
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
import { pageUsers, createUser, updateUser, deleteUser, resetPassword, listRoles } from '@/api/user'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const roles = ref([])
const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const query = reactive({ page: 1, size: 10, keyword: '', roleId: null, status: null })

const form = reactive({
  userNum: '',
  userName: '',
  phone: '',
  roleId: 0,
  status: 1
})

const rules = {
  userNum: [
    { required: true, message: '请输入登录账号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9]{4,20}$/, message: '账号需为 4-20 位字母或数字', trigger: 'blur' }
  ],
  userName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  roleId: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

function roleTagType(roleId) {
  return { 2: 'danger', 1: 'warning', 0: 'primary' }[roleId] || 'info'
}

async function load() {
  loading.value = true
  try {
    const data = await pageUsers({ ...query })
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
  query.keyword = ''
  query.roleId = null
  query.status = null
  query.page = 1
  load()
}

function handleSizeChange() {
  query.page = 1
  load()
}

function resetForm() {
  Object.assign(form, { userNum: '', userName: '', phone: '', roleId: 0, status: 1 })
}

function openCreate() {
  editing.value = false
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = true
  editingId.value = row.userId
  Object.assign(form, {
    userNum: row.userNum,
    userName: row.userName,
    phone: row.phone || '',
    roleId: row.roleId,
    status: row.status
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
      await updateUser(editingId.value, { ...form })
      ElMessage.success('用户信息已更新')
    } else {
      await createUser({ ...form })
      ElMessage.success('用户创建成功，初始密码 123456')
    }
    dialogVisible.value = false
    load()
  } catch (e) {
    // 拦截器提示
  } finally {
    saving.value = false
  }
}

async function handleReset(row) {
  try {
    await ElMessageBox.confirm(`确定将账号「${row.userNum}」的密码重置为 123456 吗？`, '重置密码', {
      type: 'warning',
      confirmButtonText: '重置',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await resetPassword(row.userId)
  ElMessage.success('密码已重置为 123456')
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除账号「${row.userNum} · ${row.userName}」吗？删除后不可恢复。`, '删除用户', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteUser(row.userId)
  ElMessage.success('用户已删除')
  if (rows.value.length === 1 && query.page > 1) query.page--
  load()
}

onMounted(async () => {
  load()
  try {
    roles.value = await listRoles()
  } catch (e) {
    roles.value = [
      { roleId: 0, roleName: '学生' },
      { roleId: 1, roleName: '教师' },
      { roleId: 2, roleName: '管理员' }
    ]
  }
})
</script>
