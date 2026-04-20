import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '../store/auth'

const routes: RouteRecordRaw[] = [
  { path: '/login', name: 'Login', component: () => import('../views/LoginView.vue') },
  { path: '/sso/callback', name: 'SsoCallback', component: () => import('../views/SsoCallbackView.vue') },
  {
    path: '/',
    name: 'Layout',
    component: () => import('../views/LayoutView.vue'),
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'Dashboard', component: () => import('../views/DashboardView.vue') },
      { path: 'system/users', name: 'UserManage', component: () => import('../views/UserManageView.vue') },
      { path: 'system/roles', name: 'RoleManage', component: () => import('../views/RoleManageView.vue') },
      { path: 'system/super-admin', name: 'SuperAdmin', component: () => import('../views/SuperAdminView.vue') },
      { path: 'system/menus', name: 'MenuManage', component: () => import('../views/MenuManageView.vue') },
      { path: 'system/systems', name: 'SystemManage', component: () => import('../views/SystemManageView.vue') },
      { path: 'system/projects', name: 'ProjectManage', component: () => import('../views/ProjectManageView.vue') },
      { path: 'ai-assistant', name: 'AiAssistant', component: () => import('../views/AiAssistantView.vue') },
      { path: 'profile', name: 'Profile', component: () => import('../views/ProfileView.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.path === '/login' || to.path === '/sso/callback') {
    if (to.path === '/login' && auth.isLogin) return '/'
    return true
  }

  if (!auth.isLogin) return '/login'

  if (!auth.user) {
    try {
      await auth.loadProfile()
    } catch {
      auth.logout()
      return '/login'
    }
  }

  const menuPaths = new Set(auth.menus.map((m) => m.path))
  const whiteInnerPaths = new Set(['/profile', '/ai-assistant'])
  if (to.path !== '/' && !menuPaths.has(to.path) && !whiteInnerPaths.has(to.path)) {
    return '/dashboard'
  }

  return true
})

export default router
