<template>
  <div class="login-page">
    <div class="mask"></div>

    <div class="login-card">
      <h2>基于RABC+AI权限准入系统</h2>

      <form v-if="step === 'login'" class="form" @submit.prevent="onSubmit">
        <div class="field"><input id="username" name="username" autocomplete="username" v-model="username" placeholder="请输入用户名" /></div>
        <div class="field"><input id="password" name="password" autocomplete="current-password" v-model="password" type="password" placeholder="请输入密码" /></div>

        <div class="field captcha-row">
          <input id="captchaInput" name="captchaInput" autocomplete="off" v-model="captchaInput" placeholder="请输入验证码" />
          <button type="button" class="captcha-box" @click="refreshCaptcha" title="点击切换验证码">{{ captchaText }}</button>
        </div>

        <label class="remember">
          <input id="rememberPassword" name="rememberPassword" v-model="rememberPassword" type="checkbox" class="remember-checkbox" />
          <span>记住密码</span>
        </label>

        <button class="login-btn" :disabled="loading" type="submit">{{ loading ? '登录中...' : '登 录' }}</button>
      </form>

      <form v-else class="form" @submit.prevent="onVerifyChallenge">
        <p class="tip">检测到中风险行为，请输入二次验证码（演示：123456）</p>
        <div class="field"><input id="otpCode" name="otpCode" autocomplete="one-time-code" v-model="otpCode" placeholder="请输入验证码" /></div>
        <button class="login-btn" :disabled="loading" type="submit">{{ loading ? '验证中...' : '提交验证' }}</button>
        <button class="ghost-btn" type="button" @click="resetToLogin">返回登录</button>
      </form>

      <button v-if="step === 'login'" class="sso-btn" :disabled="loading" @click="onSsoLogin">一键 SSO 登录（平台A）</button>
      <p class="meta" v-if="step === 'login'">SSO 回调地址：{{ callbackUrl }}</p>
      <p class="err" v-if="error">{{ error }}</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'
import { ssoLogin } from '../api/auth'

const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const otpCode = ref('123456')
const captchaInput = ref('')
const captchaText = ref(generateCaptcha())
const rememberPassword = ref(true)
const loading = ref(false)
const error = ref('')
const step = ref<'login' | 'challenge'>('login')

const clientId = 'platform-a'
const callbackUrl = `${window.location.origin}/sso/callback`

function generateCaptcha() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
  let text = ''
  for (let i = 0; i < 4; i += 1) {
    text += chars.charAt(Math.floor(Math.random() * chars.length))
  }
  return text
}

function refreshCaptcha() {
  captchaText.value = generateCaptcha()
}

const onSubmit = async () => {
  error.value = ''

  if (!username.value.trim() || !password.value.trim()) {
    error.value = '请输入用户名和密码'
    return
  }

  if (!captchaInput.value || captchaInput.value.trim().toUpperCase() !== captchaText.value) {
    error.value = '验证码错误，请重试'
    refreshCaptcha()
    captchaInput.value = ''
    return
  }

  loading.value = true
  try {
    const result = await auth.doLogin(username.value, password.value)
    if (result.challengeRequired) {
      step.value = 'challenge'
      return
    }
    await auth.loadProfile()
    router.push('/')
  } catch (e: any) {
    error.value = e?.response?.data?.message || e?.message || '登录失败'
    refreshCaptcha()
  } finally {
    loading.value = false
  }
}

const onVerifyChallenge = async () => {
  error.value = ''
  loading.value = true
  try {
    await auth.doVerifyChallenge(otpCode.value)
    await auth.loadProfile()
    router.push('/')
  } catch (e: any) {
    error.value = e?.response?.data?.message || e?.message || '二次验证失败'
  } finally {
    loading.value = false
  }
}

const resetToLogin = () => {
  step.value = 'login'
  error.value = ''
  captchaInput.value = ''
  refreshCaptcha()
}

const onSsoLogin = async () => {
  error.value = ''
  if (!username.value.trim() || !password.value.trim()) {
    error.value = 'SSO 登录前请先输入用户名和密码'
    return
  }
  loading.value = true
  try {
    const state = Math.random().toString(36).slice(2)
    const res = await ssoLogin({
      username: username.value,
      password: password.value,
      clientId,
      redirectUri: callbackUrl,
      state
    })
    const redirect = res.data.data
    window.location.href = `${redirect}&clientId=${encodeURIComponent(clientId)}`
  } catch (e: any) {
    error.value = e?.response?.data?.message || 'SSO 登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: url('https://images.unsplash.com/photo-1473448912268-2022ce9509d8?auto=format&fit=crop&w=1600&q=80') center/cover no-repeat;
  position: relative;
}
.mask {
  position: absolute;
  inset: 0;
  background: rgba(17, 24, 39, 0.24);
}
.login-card {
  position: relative;
  z-index: 1;
  width: 360px;
  background: rgba(255,255,255,.95);
  border-radius: 4px;
  box-shadow: 0 10px 28px rgba(0,0,0,.26);
  padding: 16px 18px 14px;
}
.login-card h2 {
  margin: 0 0 14px;
  text-align: center;
  color: #4b5563;
  font-size: 20px;
  font-weight: 500;
}
.form { display: grid; gap: 10px; }
.field input {
  width: 100%;
  height: 34px;
  border: 1px solid #d1d5db;
  border-radius: 2px;
  padding: 0 10px;
  font-size: 13px;
}
.captcha-row { display: grid; grid-template-columns: 1fr 100px; gap: 8px; }
.captcha-box {
  height: 34px;
  border: 1px solid #d1d5db;
  border-radius: 2px;
  display: grid;
  place-items: center;
  font-weight: 700;
  color: #1e3a8a;
  background: #f9fafb;
  cursor: pointer;
  letter-spacing: 2px;
  user-select: none;
}
.captcha-box:hover { background: #eef2ff; }
.remember {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #6b7280;
  font-size: 13px;
}
.remember-checkbox {
  width: 14px;
  height: 14px;
  margin: 0;
}
.login-btn {
  height: 36px;
  border: none;
  border-radius: 2px;
  background: #2f86f6;
  color: #fff;
  cursor: pointer;
}
.login-btn:hover { background: #1f73df; }
.ghost-btn {
  height: 34px;
  border: 1px solid #cbd5e1;
  border-radius: 2px;
  background: #fff;
  color: #475569;
  cursor: pointer;
}
.sso-btn {
  margin-top: 10px;
  width: 100%;
  height: 34px;
  border: none;
  border-radius: 2px;
  background: #10b981;
  color: #fff;
  cursor: pointer;
}
.tip { margin: 0; font-size: 12px; color: #b45309; background: #fff7ed; border: 1px solid #fed7aa; padding: 8px; border-radius: 2px; }
.meta { margin-top: 8px; color: #6b7280; font-size: 12px; word-break: break-all; }
.err { margin-top: 8px; color: #b91c1c; font-size: 12px; }
</style>
