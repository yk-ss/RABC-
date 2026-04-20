import http from './http'

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  token: string | null
  challengeId: string | null
  challengeRequired: boolean
  challengePass: string | null
}

export interface UserInfoResponse {
  id: number
  username: string
  nickname: string
  roles: string[]
  permissions: string[]
  avatar?: string
  email?: string
  phone?: string
  gender?: 'male' | 'female'
}

export interface RouteMenu {
  path: string
  name: string
  component: string
  permission: string
}

export const login = (data: LoginRequest) =>
  http.post<{ code: number; message: string; data: LoginResponse }>('/api/auth/login', data)

export interface SsoLoginRequest extends LoginRequest {
  clientId: string
  redirectUri: string
  state?: string
}

export const ssoLogin = (data: SsoLoginRequest) =>
  http.post<{ code: number; message: string; data: string }>('/api/auth/sso/login', {
    username: data.username,
    password: data.password
  }, {
    params: {
      clientId: data.clientId,
      redirectUri: data.redirectUri,
      state: data.state
    }
  })

export const fetchMe = () =>
  http.get<{ code: number; message: string; data: UserInfoResponse }>('/api/auth/me')

export const fetchMenus = () =>
  http.get<{ code: number; message: string; data: RouteMenu[] }>('/api/auth/menus')

export interface ExchangeSsoTokenRequest {
  clientId: string
  redirectUri: string
  code: string
}

export const exchangeSsoToken = (params: ExchangeSsoTokenRequest) =>
  http.post<{ code: number; message: string; data: LoginResponse }>('/api/auth/sso/token', null, { params })

export interface VerifyChallengeRequest {
  challengeId: string
  otpCode: string
}

export const verifyChallenge = (data: VerifyChallengeRequest) =>
  http.post<{ code: number; message: string; data: LoginResponse }>('/api/auth/challenge/verify', data)

export interface ProfileUpdateRequest {
  nickname: string
  phone: string
  email: string
  gender: 'male' | 'female'
  avatar?: string
}

export const updateProfile = (data: ProfileUpdateRequest) =>
  http.put<{ code: number; message: string; data: string }>('/api/auth/profile', data)

export interface PasswordChangeRequest {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

export const changePassword = (data: PasswordChangeRequest) =>
  http.put<{ code: number; message: string; data: string }>('/api/auth/password', data)

export const verifyPasswordApi = (password: string) =>
  http.post<{ code: number; message: string; data: string }>('/api/auth/verify-password', { password })

export const logoutApi = () =>
  http.post<{ code: number; message: string; data: string }>('/api/auth/logout')
