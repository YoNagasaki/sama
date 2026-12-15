<template>
  <div class="register-page">
    <div class="register-card">
      <div class="card-head">
        <div class="logo">S</div>
        <div>
          <h2>学生注册</h2>
          <p>注册后使用学号登录，初始数据可在个人中心完善</p>
        </div>
      </div>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent @keyup.enter="submit">
        <div class="grid">
          <el-form-item label="学号" prop="stuNum">
            <el-input v-model="form.stuNum" placeholder="请输入学号" clearable />
          </el-form-item>
          <el-form-item label="姓名" prop="stuName">
            <el-input v-model="form.stuName" placeholder="请输入姓名" clearable />
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="请输入手机号" maxlength="11" clearable />
          </el-form-item>
          <el-form-item label="班级" prop="stuClass">
            <el-input v-model="form.stuClass" placeholder="如：计科1701" clearable />
          </el-form-item>
          <el-form-item label="专业" prop="major">
            <el-input v-model="form.major" placeholder="如：计算机" clearable />
          </el-form-item>
          <el-form-item label="登录密码" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="6-20 位密码" />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" show-password placeholder="请再次输入密码" />
          </el-form-item>
        </div>

        <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">
          立即注册
        </el-button>
      </el-form>

      <div class="foot">
        <span>已有账号？</span>
        <router-link to="/login">返回登录</router-link>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/auth'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  stuNum: '',
  stuName: '',
  phone: '',
  stuClass: '',
  major: '',
  password: '',
  confirmPassword: ''
})

const validateConfirm = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  stuNum: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9]{4,20}$/, message: '学号需为 4-20 位字母或数字', trigger: 'blur' }
  ],
  stuName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需为 6-20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

async function submit() {
  if (!formRef.value || loading.value) return
  loading.value = true
  try {
    await formRef.value.validate()
    await register({ ...form })
    ElMessage.success('注册成功，请使用学号登录')
    await router.replace({ path: '/login', query: { account: form.stuNum } })
  } catch (e) {
    // 提示已由拦截器处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 20px;
  background: radial-gradient(circle at 15% 15%, #dbe7ff 0, transparent 45%),
    radial-gradient(circle at 85% 80%, #e0f2fe 0, transparent 45%), #f6f8fc;
}

.register-card {
  width: 680px;
  max-width: 100%;
  background: #fff;
  border-radius: 18px;
  padding: 34px 40px 28px;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.1);
}

.card-head {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 26px;
}

.logo {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  background: linear-gradient(135deg, #3b5bdb, #6d8bff);
  color: #fff;
  font-size: 22px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.card-head h2 {
  font-size: 21px;
  color: #111827;
}

.card-head p {
  margin-top: 5px;
  font-size: 12px;
  color: #94a3b8;
}

.grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 18px;
}

.el-form-item {
  margin-bottom: 16px;
}

.el-form-item :deep(.el-form-item__label) {
  font-size: 13px;
  color: #475569;
  padding-bottom: 4px;
}

.submit {
  width: 100%;
  height: 44px;
  margin-top: 10px;
  border-radius: 10px;
  background: linear-gradient(135deg, #3b5bdb, #4f73ea);
  border: none;
  font-size: 15px;
  letter-spacing: 2px;
}

.foot {
  margin-top: 18px;
  text-align: center;
  font-size: 13px;
  color: #94a3b8;
}

.foot a {
  color: #3b5bdb;
  font-weight: 600;
  margin-left: 4px;
}

@media (max-width: 640px) {
  .register-card {
    padding: 26px 22px;
  }
  .grid {
    grid-template-columns: 1fr;
  }
}
</style>
