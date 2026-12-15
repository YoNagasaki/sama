import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const HOME = {
  2: '/admin/statistics',
  1: '/teacher/course',
  0: '/student/score'
}

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { public: true, title: '学生注册' }
  },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: () => {
      const store = useUserStore()
      if (!store.token) store.restore()
      return HOME[store.roleId] || '/login'
    },
    children: [
      {
        path: 'admin/statistics',
        component: () => import('@/views/admin/Statistics.vue'),
        meta: { title: '成绩统计', roles: [2] }
      },
      {
        path: 'admin/user',
        component: () => import('@/views/admin/UserManage.vue'),
        meta: { title: '用户管理', roles: [2] }
      },
      {
        path: 'admin/student',
        component: () => import('@/views/admin/StudentManage.vue'),
        meta: { title: '学生管理', roles: [2] }
      },
      {
        path: 'admin/teacher',
        component: () => import('@/views/admin/TeacherManage.vue'),
        meta: { title: '教师管理', roles: [2] }
      },
      {
        path: 'admin/course',
        component: () => import('@/views/admin/CourseManage.vue'),
        meta: { title: '课程管理', roles: [2] }
      },
      {
        path: 'admin/score',
        component: () => import('@/views/admin/ScoreManage.vue'),
        meta: { title: '成绩管理', roles: [2] }
      },
      {
        path: 'admin/score/batch',
        component: () => import('@/views/teacher/BatchScore.vue'),
        meta: { title: '批量批改', roles: [2] }
      },
      {
        path: 'teacher/course',
        component: () => import('@/views/teacher/MyCourses.vue'),
        meta: { title: '我的课程', roles: [1] }
      },
      {
        path: 'teacher/score',
        component: () => import('@/views/admin/ScoreManage.vue'),
        meta: { title: '成绩录入', roles: [1] }
      },
      {
        path: 'teacher/score/batch',
        component: () => import('@/views/teacher/BatchScore.vue'),
        meta: { title: '批量批改', roles: [1] }
      },
      {
        path: 'student/score',
        component: () => import('@/views/student/MyScore.vue'),
        meta: { title: '我的成绩', roles: [0] }
      },
      {
        path: 'profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const store = useUserStore()
  if (!store.token) {
    store.restore()
  }
  if (to.meta.public) {
    if (store.isLogin && to.path === '/login') {
      return HOME[store.roleId] || '/'
    }
    return true
  }
  if (!store.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.roles && !to.meta.roles.includes(store.roleId)) {
    return HOME[store.roleId] || '/login'
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? to.meta.title + ' | SAMS 学生成绩管理系统' : 'SAMS 学生成绩管理系统'
})

export default router
