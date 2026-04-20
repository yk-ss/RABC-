<template>
  <section class="profile-page">
    <div class="breadcrumb">首页 / <span>个人中心</span></div>

    <div class="profile-grid">
      <aside class="info-card">
        <h3>个人信息</h3>
        <div class="avatar-wrap">
          <img class="avatar" :src="avatarUrl" alt="avatar" />
          <label class="upload-btn">
            上传头像
            <input type="file" accept="image/*" @change="onAvatarChange" />
          </label>
        </div>
        <ul>
          <li><label>用户名称</label><span>{{ form.nickname || auth.user?.username || '-' }}</span></li>
          <li><label>手机号码</label><span>{{ form.phone || '-' }}</span></li>
          <li><label>用户邮箱</label><span>{{ form.email || '-' }}</span></li>
          <li><label>所属角色</label><span>{{ auth.user?.roles?.join(' / ') || '-' }}</span></li>
          <li><label>创建日期</label><span>{{ createdAt }}</span></li>
        </ul>
      </aside>

      <section class="main-card">
        <h3>基本资料</h3>
        <div class="tabs">
          <button :class="{ active: activeTab === 'profile' }" @click="activeTab = 'profile'">基本资料</button>
          <button :class="{ active: activeTab === 'password' }" @click="activeTab = 'password'">修改密码</button>
        </div>

        <form v-if="activeTab === 'profile'" class="form" @submit.prevent="saveProfile">
          <label><span>* 用户昵称</span><input v-model.trim="form.nickname" required /></label>
          <label><span>* 手机号码</span><input v-model.trim="form.phone" required /></label>
          <label><span>* 邮箱</span><input v-model.trim="form.email" type="email" required /></label>
          <label>
            <span>性别</span>
            <div class="gender">
              <label><input v-model="form.gender" type="radio" value="male" /> 男</label>
              <label><input v-model="form.gender" type="radio" value="female" /> 女</label>
            </div>
          </label>
          <div class="actions">
            <button class="btn btn-primary">保存</button>
            <button class="btn btn-danger" type="button" @click="resetProfile">关闭</button>
          </div>
        </form>

        <form v-else class="form" @submit.prevent="changePasswordAction">
          <label><span>* 当前密码</span><input v-model="pwd.oldPwd" type="password" required /></label>
          <label><span>* 新密码</span><input v-model="pwd.newPwd" type="password" required /></label>
          <p class="pwd-strength">密码强度：<b :class="`lv-${passwordStrength}`">{{ passwordStrength }}</b></p>
          <label><span>* 确认密码</span><input v-model="pwd.confirmPwd" type="password" required /></label>
          <div class="actions">
            <button class="btn btn-primary">保存</button>
            <button class="btn btn-danger" type="button" @click="resetPwd">关闭</button>
          </div>
        </form>

        <p v-if="msg" class="msg">{{ msg }}</p>
      </section>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useAuthStore } from '../store/auth'
import { changePassword, updateProfile } from '../api/auth'

const getApiError = (e: any, fallback: string) => e?.response?.data?.message || e?.message || fallback

const auth = useAuthStore()
const activeTab = ref<'profile' | 'password'>('profile')
const msg = ref('')
const loading = ref(false)
const passwordStrength = computed(() => {
  const v = pwd.value.newPwd || ''
  let score = 0
  if (v.length >= 8) score++
  if (/[A-Z]/.test(v) && /[a-z]/.test(v)) score++
  if (/\d/.test(v)) score++
  if (/[^A-Za-z0-9]/.test(v)) score++
  if (score <= 1) return '弱'
  if (score <= 3) return '中'
  return '强'
})

const avatarUrl = computed(() => form.value.avatar || auth.user?.avatar || 'https://images.unsplash.com/photo-1438761681033-6461ffad8d80?auto=format&fit=crop&w=200&q=60')
const createdAt = computed(() => new Date().toLocaleString('zh-CN'))

const form = ref({
  nickname: auth.user?.nickname || '',
  phone: auth.user?.phone || '15888888888',
  email: auth.user?.email || 'ry@163.com',
  gender: (auth.user?.gender as 'male' | 'female' | undefined) || 'female',
  avatar: auth.user?.avatar || ''
})

const pwd = ref({ oldPwd: '', newPwd: '', confirmPwd: '' })

const saveProfile = async () => {
  loading.value = true
  try {
    await updateProfile({
      nickname: form.value.nickname,
      phone: form.value.phone,
      email: form.value.email,
      gender: form.value.gender,
      avatar: form.value.avatar
    })
    msg.value = '个人资料已保存'
    if (auth.user) {
      auth.user.nickname = form.value.nickname
      auth.user.phone = form.value.phone
      auth.user.email = form.value.email
      auth.user.gender = form.value.gender
      auth.user.avatar = form.value.avatar
    }
  } catch (e) {
    msg.value = getApiError(e, '保存资料失败')
  } finally {
    loading.value = false
  }
}

const resetProfile = () => {
  form.value.nickname = auth.user?.nickname || ''
  form.value.phone = auth.user?.phone || '15888888888'
  form.value.email = auth.user?.email || 'ry@163.com'
  form.value.gender = (auth.user?.gender as 'male' | 'female' | undefined) || 'female'
  form.value.avatar = auth.user?.avatar || ''
  msg.value = '已恢复初始资料'
}

const isStrongPassword = (v: string) => /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$/.test(v)

const changePasswordAction = async () => {
  if (pwd.value.newPwd !== pwd.value.confirmPwd) {
    msg.value = '两次输入的新密码不一致'
    return
  }
  if (!isStrongPassword(pwd.value.newPwd)) {
    msg.value = '新密码需至少8位，且包含大小写字母、数字和特殊字符'
    return
  }
  loading.value = true
  try {
    await changePassword({ oldPassword: pwd.value.oldPwd, newPassword: pwd.value.newPwd, confirmPassword: pwd.value.confirmPwd })
    msg.value = '密码修改成功'
    pwd.value = { oldPwd: '', newPwd: '', confirmPwd: '' }
  } catch (e) {
    msg.value = getApiError(e, '修改密码失败')
  } finally {
    loading.value = false
  }
}

const resetPwd = () => {
  pwd.value = { oldPwd: '', newPwd: '', confirmPwd: '' }
  msg.value = '已清空密码输入'
}

const onAvatarChange = (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    msg.value = '请选择图片文件'
    return
  }
  if (file.size > 1024 * 1024 * 2) {
    msg.value = '头像大小不能超过 2MB'
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    form.value.avatar = String(reader.result || '')
    msg.value = '头像已更新，点击“保存”后生效'
  }
  reader.readAsDataURL(file)
}
</script>

<style scoped>
.profile-page { padding: 10px; }
.breadcrumb { color: #6b7280; font-size: 13px; margin: 0 0 10px; }
.breadcrumb span { color: #16a34a; }
.profile-grid { display: grid; grid-template-columns: 260px 1fr; gap: 12px; }
.info-card, .main-card { background: #fff; border: 1px solid #e5e7eb; border-radius: 6px; box-shadow: 0 2px 10px rgba(0,0,0,.04); }
.info-card { padding: 14px; }
.info-card h3 { margin: 0 0 14px; font-size: 24px; font-weight: 500; }
.avatar-wrap { display: grid; justify-items: center; gap: 8px; margin-bottom: 10px; }
.avatar { width: 110px; height: 110px; border-radius: 50%; object-fit: cover; display: block; }
.upload-btn { position: relative; font-size: 12px; color: #1d4ed8; cursor: pointer; }
.upload-btn input { position: absolute; inset: 0; opacity: 0; cursor: pointer; }
.info-card ul { list-style: none; margin: 0; padding: 0; }
.info-card li { display: flex; justify-content: space-between; border-bottom: 1px solid #f1f5f9; padding: 8px 0; font-size: 13px; }
.info-card label { color: #6b7280; }

.main-card { padding: 14px 16px; }
.main-card h3 { margin: 0; font-size: 22px; font-weight: 500; }
.tabs { margin: 12px 0 16px; display: flex; gap: 18px; border-bottom: 1px solid #e5e7eb; }
.tabs button { border: none; background: transparent; color: #6b7280; padding: 0 0 10px; cursor: pointer; font-size: 15px; }
.tabs button.active { color: #1d4ed8; border-bottom: 2px solid #3b82f6; }
.form { display: grid; gap: 12px; max-width: 640px; }
.form label { display: grid; grid-template-columns: 100px 1fr; align-items: center; gap: 12px; }
.form span { color: #4b5563; font-size: 14px; }
.form input { height: 36px; border: 1px solid #d1d5db; border-radius: 4px; padding: 0 10px; }
.gender { display: flex; align-items: center; gap: 16px; }
.gender label { display: inline-flex; align-items: center; gap: 6px; grid-template-columns: none; }
.gender input[type='radio'] { width: 16px; height: 16px; accent-color: #3b82f6; }
.actions { margin-left: 112px; display: flex; gap: 10px; }
.btn { border: none; height: 34px; padding: 0 18px; border-radius: 4px; cursor: pointer; color: #fff; }
.btn-primary { background: #3b82f6; }
.btn-danger { background: #ef4444; }
.pwd-strength { margin: -2px 0 0 112px; font-size: 12px; color: #6b7280; }
.lv-弱 { color: #dc2626; }
.lv-中 { color: #d97706; }
.lv-强 { color: #16a34a; }
.msg { margin-top: 12px; color: #2563eb; font-size: 13px; }

@media (max-width: 980px) {
  .profile-grid { grid-template-columns: 1fr; }
  .form label { grid-template-columns: 1fr; gap: 6px; }
  .actions { margin-left: 0; }
  .pwd-strength { margin-left: 0; }
}
</style>
