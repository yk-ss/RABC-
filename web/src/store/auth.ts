import { defineStore } from 'pinia'
import {
  fetchMe,
  fetchMenus,
  login,
  logoutApi,
  verifyChallenge,
  type LoginResponse,
  type RouteMenu,
  type UserInfoResponse
} from '../api/auth'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    challengePass: localStorage.getItem('challengePass') || '',
    pendingChallengeId: '' as string,
    user: null as UserInfoResponse | null,
    menus: [] as RouteMenu[]
  }),
  getters: {
    isLogin: (state) => !!state.token,
    permissions: (state) => state.user?.permissions || []
  },
  actions: {
    applyLoginResult(result: LoginResponse) {
      if (result.challengeRequired) {
        this.pendingChallengeId = result.challengeId || ''
        return { challengeRequired: true as const }
      }

      if (!result.token) {
        throw new Error('登录返回缺少 token')
      }

      this.token = result.token
      localStorage.setItem('token', this.token)

      if (result.challengePass) {
        this.challengePass = result.challengePass
        localStorage.setItem('challengePass', this.challengePass)
      } else {
        this.challengePass = ''
        localStorage.removeItem('challengePass')
      }

      this.pendingChallengeId = ''
      return { challengeRequired: false as const }
    },

    async doLogin(username: string, password: string) {
      const res = await login({ username, password })
      return this.applyLoginResult(res.data.data)
    },

    async doVerifyChallenge(otpCode: string) {
      if (!this.pendingChallengeId) {
        throw new Error('缺少 challengeId，请重新登录')
      }
      const res = await verifyChallenge({
        challengeId: this.pendingChallengeId,
        otpCode
      })
      return this.applyLoginResult(res.data.data)
    },

    async loadProfile() {
      const [meRes, menuRes] = await Promise.all([fetchMe(), fetchMenus()])
      this.user = meRes.data.data
      this.menus = menuRes.data.data
    },

    async logout() {
      try {
        if (this.token) {
          await logoutApi()
        }
      } catch {
        // ignore
      }

      this.token = ''
      this.challengePass = ''
      this.pendingChallengeId = ''
      this.user = null
      this.menus = []
      localStorage.removeItem('token')
      localStorage.removeItem('challengePass')
    }
  }
})
