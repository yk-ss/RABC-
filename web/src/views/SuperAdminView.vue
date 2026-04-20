<template>
  <section class="page">
    <h2>超级管理员控制台</h2>
    <p>可直接维护用户表与角色表，页面操作即数据库增删改查。</p>

    <div class="cards">
      <div class="card"><h3>用户总数</h3><strong>{{ users.length }}</strong></div>
      <div class="card"><h3>角色总数</h3><strong>{{ roles.length }}</strong></div>
      <div class="card"><h3>启用用户</h3><strong>{{ enabledUsers }}</strong></div>
      <div class="card"><h3>启用角色</h3><strong>{{ enabledRoles }}</strong></div>
    </div>

    <p v-if="message" class="msg">{{ message }}</p>

    <div class="grid">
      <section class="panel">
        <h3>快速新增用户</h3>
        <form class="form" @submit.prevent="onCreateUser">
          <input v-model.trim="userForm.username" placeholder="用户名" required />
          <input v-model.trim="userForm.nickname" placeholder="昵称" required />
          <input v-model="userForm.password" placeholder="密码" required />
          <select v-model="userForm.roleIdStr">
            <option value="">不分配角色</option>
            <option v-for="r in roles" :key="r.id" :value="String(r.id)">{{ r.roleName }}</option>
          </select>
          <button :disabled="loading">新增用户</button>
        </form>

        <table>
          <thead><tr><th>用户名</th><th>角色</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="u in users" :key="u.id">
              <td>{{ u.username }}</td>
              <td>{{ u.roleName || '-' }}</td>
              <td>{{ u.status === 1 ? '启用' : '禁用' }}</td>
              <td>
                <button @click="toggleUserStatus(u)">{{ u.status === 1 ? '禁用' : '启用' }}</button>
                <button @click="removeUser(u.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </section>

      <section class="panel">
        <h3>快速新增角色</h3>
        <form class="form" @submit.prevent="onCreateRole">
          <input v-model.trim="roleForm.roleCode" placeholder="角色编码" required />
          <input v-model.trim="roleForm.roleName" placeholder="角色名称" required />
          <button :disabled="loading">新增角色</button>
        </form>

        <table>
          <thead><tr><th>编码</th><th>名称</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="r in roles" :key="r.id">
              <td>{{ r.roleCode }}</td>
              <td>{{ r.roleName }}</td>
              <td>{{ r.status === 1 ? '启用' : '禁用' }}</td>
              <td>
                <button @click="toggleRoleStatus(r)">{{ r.status === 1 ? '禁用' : '启用' }}</button>
                <button @click="removeRole(r.id)">删除</button>
              </td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  createRole,
  createUser,
  deleteRole,
  deleteUser,
  getApiErrorMessage,
  listRoles,
  listUsers,
  updateRole,
  updateUser,
  type RoleItem,
  type UserItem
} from '../api/admin'

const users = ref<UserItem[]>([])
const roles = ref<RoleItem[]>([])
const loading = ref(false)
const message = ref('')

const userForm = ref({ username: '', nickname: '', password: '', roleIdStr: '' })
const roleForm = ref({ roleCode: '', roleName: '' })

const enabledUsers = computed(() => users.value.filter(u => u.status === 1).length)
const enabledRoles = computed(() => roles.value.filter(r => r.status === 1).length)

const toRoleId = (value: string): number | null => (value ? Number(value) : null)

const loadData = async () => {
  loading.value = true
  try {
    const [userRes, roleRes] = await Promise.all([listUsers(), listRoles()])
    users.value = userRes.data.data
    roles.value = roleRes.data.data
  } catch (error) {
    message.value = getApiErrorMessage(error, '加载超级管理员数据失败')
  } finally {
    loading.value = false
  }
}

const onCreateUser = async () => {
  loading.value = true
  message.value = ''
  try {
    await createUser({
      username: userForm.value.username,
      nickname: userForm.value.nickname,
      password: userForm.value.password,
      roleId: toRoleId(userForm.value.roleIdStr),
      status: 1
    })
    userForm.value = { username: '', nickname: '', password: '', roleIdStr: '' }
    await loadData()
    message.value = '用户新增成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '用户新增失败')
  } finally {
    loading.value = false
  }
}

const onCreateRole = async () => {
  loading.value = true
  message.value = ''
  try {
    await createRole({ roleCode: roleForm.value.roleCode, roleName: roleForm.value.roleName, status: 1 })
    roleForm.value = { roleCode: '', roleName: '' }
    await loadData()
    message.value = '角色新增成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '角色新增失败')
  } finally {
    loading.value = false
  }
}

const toggleUserStatus = async (u: UserItem) => {
  loading.value = true
  message.value = ''
  try {
    await updateUser(u.id, {
      username: u.username,
      nickname: u.nickname,
      password: undefined,
      roleId: u.roleId,
      status: u.status === 1 ? 0 : 1
    })
    await loadData()
    message.value = '用户状态已更新'
  } catch (error) {
    message.value = getApiErrorMessage(error, '用户状态更新失败')
  } finally {
    loading.value = false
  }
}

const toggleRoleStatus = async (r: RoleItem) => {
  loading.value = true
  message.value = ''
  try {
    await updateRole(r.id, {
      roleCode: r.roleCode,
      roleName: r.roleName,
      status: r.status === 1 ? 0 : 1
    })
    await loadData()
    message.value = '角色状态已更新'
  } catch (error) {
    message.value = getApiErrorMessage(error, '角色状态更新失败')
  } finally {
    loading.value = false
  }
}

const removeUser = async (id: number) => {
  if (!window.confirm('确认删除该用户吗？')) return
  loading.value = true
  message.value = ''
  try {
    await deleteUser(id)
    await loadData()
    message.value = '用户删除成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '用户删除失败')
  } finally {
    loading.value = false
  }
}

const removeRole = async (id: number) => {
  if (!window.confirm('确认删除该角色吗？')) return
  loading.value = true
  message.value = ''
  try {
    await deleteRole(id)
    await loadData()
    message.value = '角色删除成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '角色删除失败')
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.page {
  background: var(--panel);
  border: 1px solid var(--line);
  border-radius: var(--radius);
  box-shadow: var(--shadow);
}
.page > p { color: var(--muted); margin: 0 0 14px; }
.cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin: 14px 0; }
.card {
  background: linear-gradient(180deg, #ffffff 0%, #f8fafc 100%);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 14px;
}
.card h3 { font-size: 14px; color: #334155; }
strong { font-size: 26px; color: #0f172a; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.panel {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 12px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.04);
}
.form { display: grid; grid-template-columns: repeat(2, minmax(120px, 1fr)); gap: 10px; margin-bottom: 12px; }
button { margin-right: 8px; }
td button:first-child { background: #0ea5e9; }
td button:first-child:hover { background: #0284c7; }
td button:last-child { background: var(--danger); }
td button:last-child:hover { background: #dc2626; }
@media (max-width: 1200px) {
  .cards { grid-template-columns: repeat(2, 1fr); }
  .grid { grid-template-columns: 1fr; }
}
</style>
