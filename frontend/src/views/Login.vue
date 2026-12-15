<template>
  <div class="login-page">
    <section class="hero">
      <div class="hero-inner">
        <div class="brand-row">
          <div class="logo">S</div>
          <div>
            <h1>SAMS</h1>
            <p>学生成绩管理系统</p>
          </div>
        </div>

        <h2 class="hero-title">让每一份成绩<br />都有迹可循</h2>
        <p class="hero-sub">
          基于 Spring Boot + Vue 3 的前后端分离课程项目，覆盖用户、学生、教师、课程、成绩与统计报表六大模块。
        </p>

        <ul class="hero-list">
          <li><el-icon><CircleCheckFilled /></el-icon>JWT 登录鉴权与三级角色权限控制</li>
          <li><el-icon><CircleCheckFilled /></el-icon>成绩录入、条件查询与个人成绩单</li>
          <li><el-icon><CircleCheckFilled /></el-icon>平均分、及格率与成绩分布可视化</li>
          <li><el-icon><CircleCheckFilled /></el-icon>密码 BCrypt 加密与登录失败锁定</li>
        </ul>

        <div class="hero-foot">四川传媒学院 · 《Web应用开发》课程项目 · 第三组</div>
      </div>
      <span class="orb orb-1"></span>
      <span class="orb orb-2"></span>
      <span class="orb orb-3"></span>
    </section>

    <section class="panel">
      <div class="form-wrap">
        <div class="form-head">
          <h3>欢迎回来</h3>
          <p>请使用学号、工号或管理员账号登录</p>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @keyup.enter="submit">
          <el-form-item label="登录账号" prop="username">
            <el-input v-model="form.username" size="large" placeholder="请输入账号" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="登录密码" prop="password">
            <el-input v-model="form.password" size="large" type="password" show-password placeholder="请输入密码">
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>

        <div class="links">
          <span>还没有账号？</span>
          <router-link to="/register">学生注册</router-link>
        </div>

        <div class="demo">
          <p class="demo-title">演示账号（点击快速填充）</p>
          <div class="demo-list">
            <button type="button" class="demo-item admin" @click="fill('admin', '123')">
              <strong>管理员</strong><span>admin / 123</span>
            </button>
            <button type="button" class="demo-item teacher" @click="fill('1123', '11')">
              <strong>教师</strong><span>1123 / 11</span>
            </button>
            <button type="button" class="demo-item student" @click="fill('160341', '11')">
              <strong>学生</strong><span>160341 / 11</span>
            </button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }]
}

const HOME = { 2: '/admin/statistics', 1: '/teacher/course', 0: '/student/score' }

onMounted(() => {
  if (route.query.account) {
    form.username = String(route.query.account)
  }
})

function fill(username, password) {
  form.username = username
  form.password = password
}

async function submit() {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  loading.value = true
  try {
    const data = await store.login({ username: form.username.trim(), password: form.password })
    const target = route.query.redirect && String(route.query.redirect).startsWith('/')
      ? String(route.query.redirect)
      : HOME[data.roleId] || '/'
    await router.replace(target)
  } catch (e) {
    // 错误提示已由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  background: #f6f8fc;
}

.hero {
  position: relative;
  flex: 1.08;
  min-height: 100vh;
  padding: 64px 72px;
  color: #fff;
  background: linear-gradient(135deg, #14224a 0%, #24409b 45%, #3b5bdb 78%, #4f73ea 100%);
  overflow: hidden;
  display: flex;
  align-items: center;
}

.hero-inner {
  position: relative;
  z-index: 2;
  max-width: 560px;
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 56px;
}

.logo {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.28);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: 800;
  backdrop-filter: blur(6px);
}

.brand-row h1 {
  font-size: 22px;
  letter-spacing: 3px;
}

.brand-row p {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.72);
  margin-top: 3px;
}

.hero-title {
  font-size: 44px;
  line-height: 1.25;
  font-weight: 700;
  letter-spacing: 1px;
}

.hero-sub {
  margin-top: 20px;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.75);
  max-width: 460px;
}

.hero-list {
  list-style: none;
  padding: 0;
  margin: 34px 0 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.hero-list li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: rgba(255, 255, 255, 0.88);
}

.hero-list .el-icon {
  color: #7dd3fc;
  font-size: 17px;
}

.hero-foot {
  margin-top: 64px;
  font-size: 12px;
  letter-spacing: 1px;
  color: rgba(255, 255, 255, 0.5);
}

.orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(2px);
}

.orb-1 {
  width: 420px;
  height: 420px;
  right: -140px;
  top: -120px;
  background: radial-gradient(circle at 30% 30%, rgba(96, 165, 250, 0.5), transparent 65%);
}

.orb-2 {
  width: 320px;
  height: 320px;
  right: 40px;
  bottom: -120px;
  background: radial-gradient(circle at 30% 30%, rgba(45, 212, 191, 0.35), transparent 65%);
}

.orb-3 {
  width: 180px;
  height: 180px;
  left: -60px;
  bottom: 80px;
  background: radial-gradient(circle at 30% 30%, rgba(129, 140, 248, 0.4), transparent 65%);
}

.panel {
  width: 480px;
  flex: 0 0 480px;
  min-height: 100vh;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 56px;
  box-shadow: -20px 0 60px rgba(15, 23, 42, 0.06);
}

.form-wrap {
  width: 100%;
  max-width: 360px;
}

.form-head h3 {
  font-size: 26px;
  color: #111827;
}

.form-head p {
  margin-top: 8px;
  font-size: 13px;
  color: #94a3b8;
}

.el-form {
  margin-top: 28px;
}

.el-form-item {
  margin-bottom: 20px;
}

.el-form-item :deep(.el-form-item__label) {
  color: #475569;
  font-size: 13px;
  padding-bottom: 6px;
}

.el-input :deep(.el-input__wrapper) {
  border-radius: 10px;
  padding: 4px 12px;
}

.submit {
  width: 100%;
  height: 46px;
  margin-top: 6px;
  border-radius: 10px;
  font-size: 15px;
  letter-spacing: 6px;
  background: linear-gradient(135deg, #3b5bdb, #4f73ea);
  border: none;
  box-shadow: 0 10px 20px rgba(59, 91, 219, 0.25);
}

.links {
  margin-top: 18px;
  font-size: 13px;
  color: #94a3b8;
  text-align: center;
}

.links a {
  color: #3b5bdb;
  font-weight: 600;
  margin-left: 4px;
}

.demo {
  margin-top: 34px;
  padding-top: 22px;
  border-top: 1px dashed #e2e8f0;
}

.demo-title {
  font-size: 12px;
  color: #94a3b8;
  margin-bottom: 10px;
}

.demo-list {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.demo-item {
  border: 1px solid #e6ebf5;
  background: #f8fafd;
  border-radius: 10px;
  padding: 9px 8px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 4px;
  text-align: left;
  transition: all 0.2s;
}

.demo-item:hover {
  border-color: #b9c8ff;
  background: #eef3ff;
  transform: translateY(-1px);
}

.demo-item strong {
  font-size: 12px;
  color: #1e293b;
}

.demo-item span {
  font-size: 11px;
  color: #94a3b8;
}

@media (max-width: 1080px) {
  .hero {
    padding: 48px 40px;
  }
  .hero-title {
    font-size: 34px;
  }
  .panel {
    width: 420px;
    flex-basis: 420px;
    padding: 32px;
  }
}

@media (max-width: 820px) {
  .hero {
    display: none;
  }
  .panel {
    width: 100%;
    flex: 1;
  }
}
</style>
