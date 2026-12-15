import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi, getMe } from '@/api/auth'
import { readAuth, writeAuth, clearAuth } from '@/utils/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: '',
    profile: null
  }),
  getters: {
    isLogin: (state) => Boolean(state.token),
    roleId: (state) => (state.profile ? state.profile.roleId : -1),
    roleName: (state) => (state.profile ? state.profile.roleName : ''),
    userName: (state) => (state.profile ? state.profile.userName : ''),
    userNum: (state) => (state.profile ? state.profile.userNum : '')
  },
  actions: {
    restore() {
      const data = readAuth()
      if (data && data.token) {
        this.token = data.token
        this.profile = data.profile
      }
    },
    async login(form) {
      const data = await loginApi(form)
      this.token = data.token
      this.profile = data
      writeAuth({ token: data.token, profile: data })
      return data
    },
    async refresh() {
      const data = await getMe()
      const merged = { ...this.profile, ...data, token: this.token }
      this.profile = merged
      writeAuth({ token: this.token, profile: merged })
    },
    async logout() {
      try {
        await logoutApi()
      } catch (e) {
        // 令牌过期时忽略服务端退出失败
      }
      this.token = ''
      this.profile = null
      clearAuth()
    }
  }
})
