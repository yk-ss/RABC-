import axios from 'axios'

const http = axios.create({
  baseURL: '/',
  timeout: 10000
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  const challengePass = localStorage.getItem('challengePass')

  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  if (challengePass) {
    config.headers['X-Auth-Challenge-Pass'] = challengePass
  }

  return config
})

http.interceptors.response.use(
  (res) => {
    if (res?.config?.headers && (res.config.headers as any)['X-Auth-Challenge-Pass']) {
      localStorage.removeItem('challengePass')
    }
    return res
  },
  (err) => {
    const status = err?.response?.status

    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('challengePass')
      // 避免与路由守卫冲突，只在非路由导航时重定向
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
    }

    if (status === 428 || err?.response?.headers?.['x-auth-challenge'] === 'required') {
      window.dispatchEvent(new CustomEvent('auth:challenge-required'))
    }

    return Promise.reject(err)
  }
)

export default http
