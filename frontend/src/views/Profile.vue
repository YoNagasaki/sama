<template>
  <div class="page">
    <div class="page-header">
      <div>
        <div class="page-title">个人中心</div>
        <div class="page-subtitle">查看账户信息、维护个人资料并修改登录密码</div>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="8">
        <div class="profile-card">
          <div class="profile-cover"></div>
          <el-avatar :size="76" class="profile-avatar">{{ (profile.userName || 'S').slice(0, 1) }}</el-avatar>
          <h3>{{ profile.userName }}</h3>
          <el-tag :type="roleTagType" effect="light" round>{{ profile.roleName }}</el-tag>
          <div class="profile-list">
            <div class="item"><span>登录账号</span><strong>{{ profile.userNum }}</strong></div>
            <div class="item"><span>手机号</span><strong>{{ profile.phone || '未填写' }}</strong></div>
            <div v-if="store.roleId === 0 && studentInfo" class="item"><span>班级</span><strong>{{ studentInfo.stuClass || '未填写' }}</strong></div>
            <div v-if="store.roleId === 0 && studentInfo" class="item"><span>专业</span><strong>{{ studentInfo.major || '未填写' }}</strong></div>
            <div v-if="store.roleId === 0 && studentInfo" class="item"><span>院系</span><strong>{{ studentInfo.department || '未填写' }}</strong></div>
            <div v-if="store.roleId === 1 && teacherInfo" class="item"><span>工号</span><strong>{{ teacherInfo.teaNum }}</strong></div>
            <div v-if="store.roleId === 1 && teacherInfo" class="item"><span>所任课程</span><strong>{{ teacherInfo.teaCourse || '未填写' }}</strong></div>
            <div v-if="store.roleId === 1 && teacherInfo" class="item"><span>院系</span><strong>{{ teacherInfo.department || '未填写' }}</strong></div>
          </div>
        </div>
      </el-col>

      <el-col :xs="24" :lg="16">
        <div class="card">
          <div class="card-title">基本资料</div>
          <el-form ref="baseFormRef" :model="baseForm" :rules="baseRules" label-width="90px" class="narrow-form">
            <el-form-item label="姓名" prop="userName">
              <el-input v-model="baseForm.userName" placeholder="请输入姓名" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="baseForm.phone" maxlength="11" placeholder="请输入手机号" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingBase" @click="saveBase">保存资料</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div v-if="store.roleId === 0 && studentInfo" class="card">
          <div class="card-title">学生档案</div>
          <el-form ref="studentFormRef" :model="studentForm" label-width="90px" class="narrow-form">
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item label="性别">
                  <el-select v-model="studentForm.stuSex" style="width: 100%">
                    <el-option label="男" value="男" />
                    <el-option label="女" value="女" />
                    <el-option label="未填写" value="未填写" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="年龄">
                  <el-input-number v-model="studentForm.stuAge" :min="1" :max="119" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="班级">
                  <el-input v-model="studentForm.stuClass" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="专业">
                  <el-input v-model="studentForm.major" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="院系">
                  <el-input v-model="studentForm.department" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item>
              <el-button type="primary" :loading="savingStudent" @click="saveStudent">保存档案</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div v-if="store.roleId === 1 && teacherInfo" class="card">
          <div class="card-title">教师档案</div>
          <el-form ref="teacherFormRef" :model="teacherForm" label-width="90px" class="narrow-form">
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item label="性别">
                  <el-select v-model="teacherForm.teaSex" style="width: 100%">
                    <el-option label="男" value="男" />
                    <el-option label="女" value="女" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="年龄">
                  <el-input-number v-model="teacherForm.teaAge" :min="1" :max="119" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="所任课程">
                  <el-input v-model="teacherForm.teaCourse" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="专业">
                  <el-input v-model="teacherForm.major" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="院系">
                  <el-input v-model="teacherForm.department" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item>
              <el-button type="primary" :loading="savingTeacher" @click="saveTeacher">保存档案</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div class="card">
          <div class="card-title">修改密码</div>
          <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="90px" class="narrow-form">
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入原密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-20 位新密码" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="请再次输入新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingPwd" @click="savePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getMe, updateProfile, changePassword } from '@/api/auth'
import { getMyStudent, updateMyStudent } from '@/api/student'
import { getMyTeacher, updateMyTeacher } from '@/api/teacher'

const store = useUserStore()

const baseFormRef = ref(null)
const studentFormRef = ref(null)
const teacherFormRef = ref(null)
const pwdFormRef = ref(null)

const savingBase = ref(false)
const savingStudent = ref(false)
const savingTeacher = ref(false)
const savingPwd = ref(false)

const profile = reactive({ userName: '', userNum: '', phone: '', roleName: '' })
const studentInfo = ref(null)
const teacherInfo = ref(null)

const baseForm = reactive({ userName: '', phone: '' })
const studentForm = reactive({ stuNum: '', stuName: '', stuSex: '男', stuAge: 20, stuClass: '', major: '', department: '' })
const teacherForm = reactive({ teaNum: '', teaName: '', teaSex: '男', teaAge: 30, teaCourse: '', major: '', department: '' })
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const roleTagType = computed(() => ({ 2: 'danger', 1: 'warning', 0: 'primary' }[store.roleId] || 'info'))

const baseRules = {
  userName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

const validateConfirm = (rule, value, callback) => {
  if (value !== pwdForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

async function loadBase() {
  const data = await getMe()
  Object.assign(profile, data)
  baseForm.userName = data.userName
  baseForm.phone = data.phone || ''
}

async function loadRoleInfo() {
  if (store.roleId === 0) {
    try {
      const stu = await getMyStudent()
      studentInfo.value = stu
      Object.assign(studentForm, {
        stuNum: stu.stuNum,
        stuName: stu.stuName,
        stuSex: stu.stuSex,
        stuAge: stu.stuAge,
        stuClass: stu.stuClass,
        major: stu.major,
        department: stu.department
      })
    } catch (e) {
      studentInfo.value = null
    }
  } else if (store.roleId === 1) {
    try {
      const tea = await getMyTeacher()
      teacherInfo.value = tea
      Object.assign(teacherForm, {
        teaNum: tea.teaNum,
        teaName: tea.teaName,
        teaSex: tea.teaSex,
        teaAge: tea.teaAge,
        teaCourse: tea.teaCourse,
        major: tea.major,
        department: tea.department
      })
    } catch (e) {
      teacherInfo.value = null
    }
  }
}

async function saveBase() {
  try {
    await baseFormRef.value.validate()
  } catch (e) {
    return
  }
  savingBase.value = true
  try {
    await updateProfile({ userName: baseForm.userName, phone: baseForm.phone })
    await store.refresh()
    await loadBase()
    await loadRoleInfo()
    ElMessage.success('资料已保存')
  } catch (e) {
    // 提示已处理
  } finally {
    savingBase.value = false
  }
}

async function saveStudent() {
  savingStudent.value = true
  try {
    await updateMyStudent({ ...studentForm, stuName: baseForm.userName })
    ElMessage.success('学生档案已保存')
    await loadRoleInfo()
    await loadBase()
  } catch (e) {
    // 提示已处理
  } finally {
    savingStudent.value = false
  }
}

async function saveTeacher() {
  savingTeacher.value = true
  try {
    await updateMyTeacher({ ...teacherForm, teaName: baseForm.userName })
    ElMessage.success('教师档案已保存')
    await loadRoleInfo()
    await loadBase()
  } catch (e) {
    // 提示已处理
  } finally {
    savingTeacher.value = false
  }
}

async function savePassword() {
  try {
    await pwdFormRef.value.validate()
  } catch (e) {
    return
  }
  savingPwd.value = true
  try {
    await changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功，请牢记新密码')
    Object.assign(pwdForm, { oldPassword: '', newPassword: '', confirmPassword: '' })
    pwdFormRef.value.clearValidate()
  } catch (e) {
    // 提示已处理
  } finally {
    savingPwd.value = false
  }
}

onMounted(async () => {
  store.restore()
  await loadBase()
  await loadRoleInfo()
})
</script>

<style scoped>
.el-col {
  margin-bottom: 16px;
}

.profile-card {
  background: #fff;
  border-radius: 14px;
  overflow: hidden;
  text-align: center;
  padding-bottom: 22px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04), 0 10px 28px rgba(16, 24, 40, 0.06);
}

.profile-cover {
  height: 96px;
  background: linear-gradient(120deg, #1e3a8a, #3b5bdb 60%, #6d8bff);
}

.profile-avatar {
  margin-top: -38px;
  border: 4px solid #fff;
  background: linear-gradient(135deg, #3b5bdb, #6d8bff);
  color: #fff;
  font-size: 28px;
  font-weight: 600;
}

.profile-card h3 {
  margin-top: 12px;
  font-size: 18px;
  color: #111827;
}

.profile-list {
  margin-top: 18px;
  padding: 0 22px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.profile-list .item {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  border-bottom: 1px dashed #eef1f6;
  padding-bottom: 10px;
}

.profile-list .item span {
  color: #94a3b8;
}

.profile-list .item strong {
  color: #334155;
  font-weight: 600;
  max-width: 60%;
  text-align: right;
  word-break: break-all;
}

.card-title {
  font-size: 15px;
  font-weight: 700;
  color: #111827;
  margin-bottom: 18px;
  padding-left: 10px;
  border-left: 3px solid #3b5bdb;
}

.narrow-form {
  max-width: 560px;
}
</style>
