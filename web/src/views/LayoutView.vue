<template>
  <div class="layout-shell">
    <aside class="sidebar">
      <div class="brand">
        <div>
          <h3>基于RABC+AI权限准入系统</h3>
        </div>
      </div>

      <nav class="menu-wrap">
        <div class="menu-group">
          <router-link to="/ai-assistant" class="menu-item" :class="{ active: route.path === '/ai-assistant' }">
            <span class="dot"></span>
            <span>AI助手</span>
          </router-link>
        </div>
        <div class="menu-group">
          <router-link to="/dashboard" class="menu-item" :class="{ active: route.path === '/dashboard' }">
            <span class="dot"></span>
            <span>首页</span>
          </router-link>
        </div>

        <div class="menu-group">
          <div class="group-title">系统管理</div>
          <router-link v-for="m in systemMenus" :key="m.path" :to="m.path" class="menu-item" :class="{ active: route.path === m.path }">
            <span class="dot"></span>
            <span>{{ menuNameMap[m.name] || m.name }}</span>
          </router-link>
        </div>

        <div class="menu-group">
          <div class="group-title">快捷入口</div>
          <router-link to="/profile" class="menu-item" :class="{ active: route.path === '/profile' }">
            <span class="dot"></span>
            <span>个人中心</span>
          </router-link>
        </div>
      </nav>
    </aside>

    <section class="main-area">
      <header class="topbar">
        <div class="top-left">
          <strong>{{ pageTitle }}</strong>
        </div>

        <div class="top-right">
          <div class="user-entry" @click.stop="toggleUserMenu">
            <img class="avatar" :src="auth.user?.avatar || defaultAvatar" alt="avatar" />
            <span class="nickname">{{ auth.user?.nickname || auth.user?.username || '用户' }}</span>
          </div>

          <div v-if="showUserMenu" class="user-menu" @click.stop>
            <button class="menu-btn" @click="goProfile">个人中心</button>
            <button class="menu-btn" @click="layoutSetting">布局设置</button>
            <button class="menu-btn" @click="lockScreen">锁定屏幕</button>
            <div class="line"></div>
            <button class="menu-btn danger" @click="onLogout">退出登录</button>
          </div>
        </div>
      </header>

      <main class="page-content">
        <router-view />
      </main>

      <section v-if="showLayoutModal" class="modal-mask" @click.self="showLayoutModal = false">
        <article class="layout-modal">
          <h3>个性化设置</h3>
          <p>可按需切换主题和布局密度，当前仅做前端预览。</p>
          <div class="setting-group">
            <label>主题</label>
            <select v-model="themeMode">
              <option value="light">浅色</option>
              <option value="dark">深色</option>
            </select>
          </div>
          <div class="setting-group">
            <label>布局密度</label>
            <select v-model="layoutDensity">
              <option value="normal">标准</option>
              <option value="compact">紧凑</option>
            </select>
          </div>
          <div class="actions">
            <button class="btn btn-primary" @click="showLayoutModal = false">确定</button>
          </div>
        </article>
      </section>

      <section v-if="locked" class="lock-mask">
        <div class="lock-card">
          <h3>已锁定屏幕</h3>
          <p>请输入登录密码进行解锁</p>
          <input v-model="unlockPassword" type="password" placeholder="请输入密码" />
          <div class="actions">
            <button class="btn btn-primary" @click="unlock">解锁</button>
            <button class="btn btn-ghost" @click="onLogout">退出登录</button>
          </div>
          <p v-if="lockError" class="err">{{ lockError }}</p>
        </div>
      </section>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'
import { verifyPasswordApi } from '../api/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const defaultAvatar = 'https://images.unsplash.com/photo-1438761681033-6461ffad8d80?auto=format&fit=crop&w=120&q=60'

const menuNameMap: Record<string, string> = {
  Dashboard: '首页',
  UserManage: '用户管理',
  RoleManage: '角色管理',
  SuperAdmin: '超级管理员',
  MenuManage: '菜单管理',
  SystemManage: '系统管理',
  ProjectManage: '项目管理'
}

const systemMenus = computed(() => auth.menus.filter((m) => m.path.startsWith('/system/')))
const pageTitle = computed(() => {
  if (route.path === '/profile') return '个人中心'
  const hit = auth.menus.find((m) => m.path === route.path)
  return hit ? (menuNameMap[hit.name] || hit.name) : '首页'
})

const showUserMenu = ref(false)
const locked = ref(false)
const unlockPassword = ref('')
const lockError = ref('')
const showLayoutModal = ref(false)
const themeMode = ref<'light' | 'dark'>((localStorage.getItem('ui-theme-mode') as 'light' | 'dark') || 'light')
const layoutDensity = ref<'normal' | 'compact'>((localStorage.getItem('ui-layout-density') as 'normal' | 'compact') || 'normal')

const applyUiPreference = () => {
  document.documentElement.setAttribute('data-theme-mode', themeMode.value)
  document.documentElement.setAttribute('data-layout-density', layoutDensity.value)
}

const toggleUserMenu = () => {
  showUserMenu.value = !showUserMenu.value
}

const closeMenu = () => {
  showUserMenu.value = false
}

const onDocClick = () => {
  closeMenu()
}

const goProfile = () => {
  closeMenu()
  router.push('/profile')
}

const layoutSetting = () => {
  closeMenu()
  showLayoutModal.value = true
}

const lockScreen = () => {
  closeMenu()
  locked.value = true
  lockError.value = ''
  unlockPassword.value = ''
}

const unlock = async () => {
  if (!unlockPassword.value) {
    lockError.value = '请输入密码'
    return
  }
  try {
    await verifyPasswordApi(unlockPassword.value)
    lockError.value = ''
    locked.value = false
    unlockPassword.value = ''
  } catch {
    lockError.value = '密码错误，请重试'
  }
}

const onLogout = async () => {
  await auth.logout()
  router.push('/login')
}

watch(themeMode, (val) => {
  localStorage.setItem('ui-theme-mode', val)
  applyUiPreference()
})

watch(layoutDensity, (val) => {
  localStorage.setItem('ui-layout-density', val)
  applyUiPreference()
})

onMounted(() => {
  document.addEventListener('click', onDocClick)
  applyUiPreference()
})

onBeforeUnmount(() => {
  document.removeEventListener('click', onDocClick)
})
</script>

<style scoped>
.layout-shell { display: grid; grid-template-columns: 240px 1fr; min-height: 100vh; background: #eef2f7; }
.sidebar { background: linear-gradient(180deg, #17233c 0%, #1f304f 100%); color: #dbe7ff; display: flex; flex-direction: column; }
.brand { height: 64px; display: flex; align-items: center; gap: 10px; padding: 0 16px; border-bottom: 1px solid rgba(255,255,255,.08); }
.brand-logo { width: 30px; height: 30px; border-radius: 6px; background: #1fbf75; color: #fff; display: grid; place-items: center; font-size: 14px; font-weight: 700; }
.brand h3 { margin: 0; color: #fff; font-size: 18px; }
.menu-wrap { padding: 10px 0; overflow: auto; }
.menu-group { margin-bottom: 8px; }
.group-title { color: #9fb2d4; font-size: 12px; padding: 8px 16px; }
.menu-item { display: flex; align-items: center; gap: 10px; color: #dbe7ff; text-decoration: none; padding: 11px 16px; font-size: 15px; }
.menu-item:hover { background: rgba(255,255,255,.08); }
.menu-item.active { background: #1e4f9a; color: #fff; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: #8ea4c9; }
.menu-item.active .dot { background: #fff; }

.main-area { display: flex; flex-direction: column; min-width: 0; }
.topbar { height: 56px; background: #fff; border-bottom: 1px solid #e6ebf2; display: flex; align-items: center; justify-content: space-between; padding: 0 18px; position: relative; }
.top-left strong { font-size: 16px; color: #2f3a4f; }
.top-right { position: relative; }
.user-entry { display: flex; align-items: center; gap: 8px; cursor: pointer; padding: 6px 10px; border-radius: 6px; }
.user-entry:hover { background: #f3f6fb; }
.avatar { width: 30px; height: 30px; border-radius: 50%; object-fit: cover; }
.nickname { font-size: 14px; color: #374151; }
.user-menu { position: absolute; right: 0; top: 44px; width: 150px; background: #fff; border: 1px solid #e5e7eb; border-radius: 8px; box-shadow: 0 10px 30px rgba(15,23,42,.15); z-index: 100; overflow: hidden; }
.menu-btn { width: 100%; height: 40px; border: none; background: #fff; text-align: left; padding: 0 16px; cursor: pointer; color: #4b5563; font-size: 14px; }
.menu-btn:hover { background: #f3f4f6; }
.menu-btn.danger { color: #dc2626; }
.line { height: 1px; background: #e5e7eb; }

.page-content { padding: 14px; }

.lock-mask { position: fixed; inset: 0; background: rgba(15,23,42,.45); display: grid; place-items: center; z-index: 1200; }
.lock-card { width: min(360px, calc(100vw - 24px)); background: #fff; border-radius: 10px; padding: 18px; box-shadow: 0 16px 36px rgba(15,23,42,.25); }
.lock-card h3 { margin: 0 0 8px; }
.lock-card p { margin: 0 0 12px; color: #6b7280; }
.lock-card input { width: 100%; height: 36px; border: 1px solid #d1d5db; border-radius: 6px; padding: 0 10px; }
.modal-mask { position: fixed; inset: 0; background: rgba(0,0,0,.45); display: grid; place-items: center; z-index: 1300; }
.layout-modal { width: min(420px, calc(100vw - 24px)); background: #fff; border-radius: 10px; box-shadow: 0 18px 44px rgba(15,23,42,.22); padding: 18px; display: grid; gap: 10px; }
.layout-modal h3 { margin: 0; font-size: 18px; }
.layout-modal p { margin: 0; color: #6b7280; font-size: 13px; }
.setting-group { display: grid; gap: 6px; }
.setting-group label { font-size: 13px; color: #374151; }
.setting-group select { border: 1px solid #d1d5db; border-radius: 6px; height: 36px; padding: 0 10px; }
.actions { margin-top: 12px; display: flex; justify-content: flex-end; gap: 8px; }
.btn { border: none; border-radius: 6px; height: 34px; padding: 0 12px; cursor: pointer; }
.btn-primary { background: #2563eb; color: #fff; }
.btn-ghost { background: #fff; color: #374151; border: 1px solid #d1d5db; }
.err { margin-top: 10px; color: #dc2626; font-size: 13px; }

@media (max-width: 960px) {
  .layout-shell { grid-template-columns: 70px 1fr; }
  .brand h3, .group-title, .menu-item span:last-child, .nickname { display: none; }
  .menu-item { justify-content: center; }
}
</style>
