<template>
  <div class="shell">
    <aside class="sidebar" :class="{ collapsed }">
      <div class="brand" @click="router.push('/')">
        <div class="brand-logo">S</div>
        <div v-show="!collapsed" class="brand-text">
          <strong>SAMS</strong>
          <span>学生成绩管理系统</span>
        </div>
      </div>

      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="route.path"
          :collapse="collapsed"
          :collapse-transition="false"
          router
          class="side-menu"
          background-color="transparent"
          text-color="#c7d2e4"
          active-text-color="#ffffff"
        >
          <template v-for="group in menuGroups" :key="group.title">
            <div v-show="!collapsed" class="menu-label">{{ group.title }}</div>
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <template #title>{{ item.title }}</template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>

      <div v-show="!collapsed" class="sidebar-foot">
        <p>四川传媒学院</p>
        <span>Web 应用开发 · 第三组</span>
      </div>
    </aside>

    <div class="main">
      <header class="topbar">
        <div class="topbar-left">
          <button class="icon-btn" type="button" @click="collapsed = !collapsed">
            <el-icon><Expand v-if="collapsed" /><Fold v-else /></el-icon>
          </button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>{{ roleLabel }}</el-breadcrumb-item>
            <el-breadcrumb-item>{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="topbar-right">
          <el-tag round effect="plain" class="role-tag">{{ roleLabel }}</el-tag>
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-chip">
              <el-avatar :size="34" class="avatar">{{ initial }}</el-avatar>
              <div class="user-meta">
                <strong>{{ store.userName || '未登录' }}</strong>
                <span>{{ store.userNum }}</span>
              </div>
              <el-icon class="arrow"><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile"><el-icon><User /></el-icon>个人中心</el-dropdown-item>
                <el-dropdown-item command="logout" divided><el-icon><SwitchButton /></el-icon>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const collapsed = ref(false)

store.restore()

const roleLabel = computed(() => ({ 2: '管理员', 1: '教师', 0: '学生' }[store.roleId] || '访客'))

const currentTitle = computed(() => route.meta.title || '工作台')

const initial = computed(() => (store.userName ? store.userName.slice(0, 1) : 'S'))

const menuGroups = computed(() => {
  if (store.roleId === 2) {
    return [
      {
        title: '数据总览',
        items: [{ path: '/admin/statistics', title: '成绩统计', icon: 'DataAnalysis' }]
      },
      {
        title: '基础数据',
        items: [
          { path: '/admin/user', title: '用户管理', icon: 'UserFilled' },
          { path: '/admin/student', title: '学生管理', icon: 'User' },
          { path: '/admin/teacher', title: '教师管理', icon: 'Avatar' },
          { path: '/admin/course', title: '课程管理', icon: 'Reading' }
        ]
      },
      {
        title: '成绩中心',
        items: [{ path: '/admin/score', title: '成绩管理', icon: 'Tickets' }]
      },
      {
        title: '账户',
        items: [{ path: '/profile', title: '个人中心', icon: 'Setting' }]
      }
    ]
  }
  if (store.roleId === 1) {
    return [
      {
        title: '教学管理',
        items: [
          { path: '/teacher/course', title: '我的课程', icon: 'Reading' },
          { path: '/teacher/score', title: '成绩录入', icon: 'EditPen' }
        ]
      },
      {
        title: '账户',
        items: [{ path: '/profile', title: '个人中心', icon: 'Setting' }]
      }
    ]
  }
  return [
    {
      title: '我的学习',
      items: [{ path: '/student/score', title: '我的成绩', icon: 'DataLine' }]
    },
    {
      title: '账户',
      items: [{ path: '/profile', title: '个人中心', icon: 'Setting' }]
    }
  ]
})

async function handleCommand(command) {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出当前账号吗？', '退出登录', {
        confirmButtonText: '退出',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch (e) {
      return
    }
    await store.logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }
}
</script>

<style scoped>
.shell {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--sams-bg);
}

.sidebar {
  width: 236px;
  flex: 0 0 236px;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #111c34 0%, #17233d 60%, #101a30 100%);
  color: #e2e8f0;
  transition: width 0.2s ease, flex-basis 0.2s ease;
  overflow: hidden;
}

.sidebar.collapsed {
  width: 72px;
  flex-basis: 72px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 22px 18px 18px;
  cursor: pointer;
  white-space: nowrap;
}

.brand-logo {
  width: 38px;
  height: 38px;
  flex: 0 0 38px;
  border-radius: 11px;
  background: linear-gradient(135deg, #6d8bff, #38bdf8);
  color: #fff;
  font-weight: 800;
  font-size: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 16px rgba(56, 189, 248, 0.35);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.brand-text strong {
  font-size: 17px;
  letter-spacing: 2px;
}

.brand-text span {
  font-size: 11px;
  color: #93a4bd;
  margin-top: 3px;
}

.menu-scroll {
  flex: 1;
}

.menu-label {
  padding: 16px 22px 6px;
  font-size: 11px;
  letter-spacing: 1.5px;
  color: #64748b;
}

.side-menu {
  border-right: none;
  padding: 0 10px;
}

.side-menu :deep(.el-menu-item) {
  height: 46px;
  line-height: 46px;
  margin: 4px 0;
  border-radius: 10px;
  font-size: 14px;
}

.side-menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.06);
}

.side-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #3b5bdb, #4f73ea);
  box-shadow: 0 8px 18px rgba(59, 91, 219, 0.35);
}

.sidebar-foot {
  padding: 16px 22px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  font-size: 11px;
  color: #8296b0;
  line-height: 1.7;
  white-space: nowrap;
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  height: 64px;
  flex: 0 0 64px;
  background: #fff;
  border-bottom: 1px solid #eef1f6;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.icon-btn {
  border: none;
  background: #f1f5fb;
  color: #47536b;
  width: 34px;
  height: 34px;
  border-radius: 9px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s;
}

.icon-btn:hover {
  background: #e3eaf8;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.role-tag {
  background: #eef2ff;
  border-color: #cdd8ff;
  color: #3b5bdb;
  font-weight: 600;
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px 6px;
  border-radius: 10px;
  transition: background 0.2s;
}

.user-chip:hover {
  background: #f5f7fb;
}

.avatar {
  background: linear-gradient(135deg, #3b5bdb, #6d8bff);
  color: #fff;
  font-weight: 600;
}

.user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.user-meta strong {
  font-size: 13px;
  color: #1f2937;
}

.user-meta span {
  font-size: 11px;
  color: #94a3b8;
}

.arrow {
  color: #94a3b8;
  font-size: 12px;
}

.content {
  flex: 1;
  overflow: auto;
  padding: 20px 24px 28px;
}

@media (max-width: 900px) {
  .sidebar {
    width: 72px;
    flex-basis: 72px;
  }
  .brand-text,
  .sidebar-foot,
  .menu-label {
    display: none !important;
  }
  .role-tag {
    display: none;
  }
}
</style>
