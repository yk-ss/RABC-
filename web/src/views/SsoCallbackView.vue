<template>
  <div class="sso-callback">
    <div class="card">
      <h2>单点登录处理中...</h2>
      <p v-if="status === 'loading'">正在交换授权码，请稍候。</p>
      <p v-else-if="status === 'error'" class="error">{{ error }}</p>
      <p v-else>登录成功，正在跳转...</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'
import { exchangeSsoToken } from '../api/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const status = ref<'loading' | 'success' | 'error'>('loading')
const error = ref('')

onMounted(async () => {
  const code = (route.query.code as string) || ''
  const clientId = (route.query.clientId as string) || 'platform-a'
  const redirectUri = window.location.origin + '/sso/callback'

  if (!code) {
    status.value = 'error'
    error.value = '缺少授权码 code'
    return
  }

  try {
    const res = await exchangeSsoToken({ clientId, redirectUri, code })
    const result = auth.applyLoginResult(res.data.data)
    if (result.challengeRequired) {
      status.value = 'error'
      error.value = 'SSO 登录触发二次验证，请返回登录页完成验证'
      return
    }
    await auth.loadProfile()
    status.value = 'success'
    await router.replace('/')
  } catch (e: any) {
    status.value = 'error'
    error.value = e?.response?.data?.message || 'SSO 登录失败'
  }
})
</script>

<style scoped>
.sso-callback { display: grid; place-items: center; min-height: 100vh; background: #f5f7fb; }
.card { width: 360px; padding: 24px; border-radius: 12px; background: #fff; box-shadow: 0 8px 28px rgba(0,0,0,.08); text-align: center; }
.error { color: #ef4444; }
</style>
