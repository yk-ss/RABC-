<template>
  <section class="user-page">
    <header class="page-header">
      <div>
        <h2>用户管理</h2>
        <p>维护用户账号、角色与状态信息。</p>
      </div>
      <div class="header-actions">
        <button class="btn btn-ghost" :disabled="loading" @click="loadUsersOnly">刷新数据</button>
        <button class="btn btn-ghost" :disabled="loading" @click="triggerImport">批量导入</button>
        <button class="btn btn-ghost" :disabled="loading" @click="downloadImportTemplate">下载模板</button>
        <button class="btn btn-ghost" :disabled="loading || users.length === 0" @click="exportUsers">批量导出</button>
        <button class="btn btn-primary" :disabled="loading" @click="openCreateModal">新增用户</button>
        <input ref="fileInputRef" type="file" accept=".xlsx,.xls,.csv" class="hidden-input" @change="onFileSelected" />
      </div>
    </header>


    <div class="toolbar">
      <input v-model.trim="query.username" placeholder="按用户名搜索" />
      <input v-model.trim="query.nickname" placeholder="按昵称搜索" />
      <select v-model="query.status">
        <option value="all">全部状态</option>
        <option value="1">启用</option>
        <option value="0">禁用</option>
      </select>
      <select v-model.number="query.size">
        <option :value="5">5 条/页</option>
        <option :value="10">10 条/页</option>
        <option :value="20">20 条/页</option>
      </select>
    </div>

    <div class="batch-bar">
      <button class="btn btn-ghost" :disabled="selectedUserIds.length === 0 || loading" @click="batchSetStatus(1)">批量启用</button>
      <button class="btn btn-ghost" :disabled="selectedUserIds.length === 0 || loading" @click="batchSetStatus(0)">批量禁用</button>
      <button class="btn btn-danger" :disabled="selectedUserIds.length === 0 || loading" @click="batchDelete">批量删除</button>
      <span>已选 {{ selectedUserIds.length }} 项</span>
    </div>

    <transition name="toast-fade">
      <div v-if="message" :class="['toast-msg', messageType === 'success' ? 'toast-success' : 'toast-error']" role="status" aria-live="polite">
        <span class="toast-icon" aria-hidden="true">{{ messageType === 'success' ? '✓' : '!' }}</span>
        <span class="toast-text">{{ message }}</span>
        <button class="toast-close" type="button" @click="closeToast" aria-label="关闭提示">×</button>
      </div>
    </transition>

    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th style="width: 44px;">
              <input type="checkbox" class="ui-check" :checked="allChecked" @change="toggleAll(($event.target as HTMLInputElement).checked)" />
            </th>
            <th @click="toggleSort('id')">ID</th>
            <th @click="toggleSort('username')">用户名</th>
            <th @click="toggleSort('nickname')">昵称</th>
            <th>角色</th>
            <th @click="toggleSort('status')">状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in users" :key="u.id" :class="{ selected: selectedUserIds.includes(u.id) }">
            <td>
              <input type="checkbox" class="ui-check" :checked="selectedUserIds.includes(u.id)" @change="toggleOne(u.id, ($event.target as HTMLInputElement).checked)" />
            </td>
            <td>{{ u.id }}</td>
            <td>{{ u.username }}</td>
            <td>{{ u.nickname }}</td>
            <td>{{ u.roleName || '-' }}</td>
            <td>
              <span :class="['tag', u.status === 1 ? 'tag-enable' : 'tag-disable']">{{ u.status === 1 ? '启用' : '禁用' }}</span>
            </td>
            <td class="ops">
              <button class="btn btn-small btn-edit" @click="startEdit(u)">编辑</button>
              <button class="btn btn-small btn-info" @click="toggleStatus(u)">{{ u.status === 1 ? '禁用' : '启用' }}</button>
              <button class="btn btn-small btn-danger" @click="openDeleteModal(u)">删除</button>
            </td>
          </tr>
          <tr v-if="users.length === 0">
            <td colspan="7" class="empty">暂无用户数据</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="pager">
      <button class="btn btn-ghost" @click="goPage(query.page - 1)" :disabled="query.page <= 1">上一页</button>
      <span>第 {{ query.page }} / {{ totalPages }} 页，共 {{ total }} 条</span>
      <button class="btn btn-ghost" @click="goPage(query.page + 1)" :disabled="query.page >= totalPages">下一页</button>
    </div>

    <section v-if="showCreateModal" class="modal-mask" @click.self="showCreateModal = false">
      <article class="modal-card">
        <header class="modal-header">
          <h3>新增用户</h3>
          <button class="icon-close" type="button" @click="showCreateModal = false">×</button>
        </header>
        <form class="modal-form" @submit.prevent="onCreate">
          <label><span>用户名</span><input v-model="createForm.username" required /></label>
          <label><span>昵称</span><input v-model="createForm.nickname" required /></label>
          <label><span>密码</span><input v-model="createForm.password" required /></label>
          <label>
            <span>选择系统</span>
            <select v-model.number="createForm.systemId" @change="onCreateSystemChange" required>
              <option v-for="s in systems" :key="s.id" :value="s.id">{{ s.systemName }} ({{ s.systemCode }})</option>
            </select>
          </label>
          <label>
            <span>角色（多选）</span>
            <div class="checkbox-group">
              <label v-for="r in filteredCreateRoles" :key="r.id" class="checkbox-label">
                <input type="checkbox" class="ui-check" :value="r.id" v-model="createForm.roleIds" />
                <span>{{ r.roleName }}</span>
              </label>
            </div>
          </label>
          <label>
            <span>菜单权限</span>
            <div class="perm-tree-wrapper">
              <p class="perm-count">已选择 {{ createCheckedMenuIds.length }} 项</p>
              <div v-if="createMenuTree.length === 0" class="perm-empty">暂无菜单可分配</div>
              <ul v-else class="perm-tree compact-tree uniform-tree">
                <li v-for="n1 in createMenuTree" :key="n1.id">
                  <label><input type="checkbox" class="ui-check" :checked="isChecked(createCheckedMenuIds, n1.id)" @change="toggleCreateNode(n1, ($event.target as HTMLInputElement).checked)" /><span>{{ n1.name }}</span></label>
                  <ul v-if="n1.children.length" class="perm-children">
                    <li v-for="n2 in n1.children" :key="n2.id">
                      <label><input type="checkbox" class="ui-check" :checked="isChecked(createCheckedMenuIds, n2.id)" @change="toggleCreateNode(n2, ($event.target as HTMLInputElement).checked)" /><span>{{ n2.name }}</span></label>
                      <ul v-if="n2.children.length" class="perm-children">
                        <li v-for="n3 in n2.children" :key="n3.id">
                          <label><input type="checkbox" class="ui-check" :checked="isChecked(createCheckedMenuIds, n3.id)" @change="toggleCreateNode(n3, ($event.target as HTMLInputElement).checked)" /><span>{{ n3.name }}</span></label>
                        </li>
                      </ul>
                    </li>
                  </ul>
                </li>
              </ul>
            </div>
          </label>
          <label>
            <span>状态</span>
            <select v-model.number="createForm.status">
              <option :value="1">启用</option>
              <option :value="0">禁用</option>
            </select>
          </label>
          <div class="modal-actions">
            <button class="btn btn-primary" :disabled="loading">保存</button>
            <button class="btn btn-ghost" type="button" @click="showCreateModal = false">取消</button>
          </div>
        </form>
      </article>
    </section>

    <section v-if="editForm" class="modal-mask" @click.self="editForm = null">
      <article class="modal-card">
        <header class="modal-header">
          <h3>编辑用户 #{{ editForm.id }}</h3>
          <button class="icon-close" type="button" @click="editForm = null">×</button>
        </header>
        <form class="modal-form" @submit.prevent="onUpdate">
          <label><span>用户名</span><input v-model="editForm.username" required /></label>
          <label><span>昵称</span><input v-model="editForm.nickname" required /></label>
          <label><span>新密码（可留空）</span><input v-model="editForm.password" /></label>
          <label>
            <span>选择系统</span>
            <select v-model.number="editForm.systemId" @change="onEditSystemChange" required>
              <option v-for="s in systems" :key="s.id" :value="s.id">{{ s.systemName }} ({{ s.systemCode }})</option>
            </select>
          </label>
          <label>
            <span>角色（多选）</span>
            <div class="checkbox-group">
              <label v-for="r in filteredEditRoles" :key="r.id" class="checkbox-label">
                <input type="checkbox" class="ui-check" :value="r.id" v-model="editForm.roleIds" />
                <span>{{ r.roleName }}</span>
              </label>
            </div>
          </label>
          <label>
            <span>菜单权限</span>
            <div class="perm-tree-wrapper">
              <p class="perm-count">已选择 {{ editCheckedMenuIds.length }} 项</p>
              <div v-if="editMenuTree.length === 0" class="perm-empty">暂无菜单可分配</div>
              <ul v-else class="perm-tree compact-tree uniform-tree">
                <li v-for="n1 in editMenuTree" :key="n1.id">
                  <label><input type="checkbox" class="ui-check" :checked="isChecked(editCheckedMenuIds, n1.id)" @change="toggleEditNode(n1, ($event.target as HTMLInputElement).checked)" /><span>{{ n1.name }}</span></label>
                  <ul v-if="n1.children.length" class="perm-children">
                    <li v-for="n2 in n1.children" :key="n2.id">
                      <label><input type="checkbox" class="ui-check" :checked="isChecked(editCheckedMenuIds, n2.id)" @change="toggleEditNode(n2, ($event.target as HTMLInputElement).checked)" /><span>{{ n2.name }}</span></label>
                      <ul v-if="n2.children.length" class="perm-children">
                        <li v-for="n3 in n2.children" :key="n3.id">
                          <label><input type="checkbox" class="ui-check" :checked="isChecked(editCheckedMenuIds, n3.id)" @change="toggleEditNode(n3, ($event.target as HTMLInputElement).checked)" /><span>{{ n3.name }}</span></label>
                        </li>
                      </ul>
                    </li>
                  </ul>
                </li>
              </ul>
            </div>
          </label>
          <label>
            <span>状态</span>
            <select v-model.number="editForm.status">
              <option :value="1">启用</option>
              <option :value="0">禁用</option>
            </select>
          </label>
          <div class="modal-actions">
            <button class="btn btn-primary" :disabled="loading">保存修改</button>
            <button class="btn btn-ghost" type="button" @click="editForm = null">取消</button>
          </div>
        </form>
      </article>
    </section>

    <section v-if="deleteTarget" class="modal-mask" @click.self="deleteTarget = null">
      <article class="confirm-card">
        <h3>删除用户</h3>
        <p>确认删除用户“{{ deleteTarget.username }}”吗？该操作不可恢复。</p>
        <div class="modal-actions">
          <button class="btn btn-danger" :disabled="loading" @click="removeUserConfirmed">确认删除</button>
          <button class="btn btn-ghost" type="button" @click="deleteTarget = null">取消</button>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import * as XLSX from 'xlsx'
import {
  createUser,
  deleteUser,
  getApiErrorMessage,
  listMenusPage,
  listRoles,
  listSystemsPage,
  listUsersPage,
  updateUser,
  type MenuItem,
  type RoleItem,
  type SystemItem,
  type UserItem,
  type UserPageQuery
} from '../api/admin'

const users = ref<UserItem[]>([])
const roles = ref<RoleItem[]>([])
const systems = ref<SystemItem[]>([])
const menus = ref<MenuItem[]>([])
const loading = ref(false)
const message = ref('')
const messageType = ref<'success' | 'error'>('success')
const total = ref(0)
let debounceTimer: number | undefined

type MenuTreeNode = MenuItem & { children: MenuTreeNode[] }

// 菜单权限选中状态
const createCheckedMenuIds = ref<number[]>([])
const editCheckedMenuIds = ref<number[]>([])

type UserImportRow = {
  username?: string
  nickname?: string
  password?: string
  roleId?: number | string
  status?: number | string
}

const fileInputRef = ref<HTMLInputElement | null>(null)

const showCreateModal = ref(false)
const createForm = ref({ username: '', nickname: '', password: '', roleIds: [] as number[], systemId: 1 as number, status: 1 })
const editForm = ref<null | { id: number; username: string; nickname: string; password: string; roleIds: number[]; systemId: number; status: number }>(null)
const deleteTarget = ref<null | { id: number; username: string }>(null)

const query = ref<Required<UserPageQuery> & { status: 'all' | '1' | '0' }>({
  username: '', nickname: '', status: 'all', page: 1, size: 10, sortBy: 'id', sortDir: 'asc'
})

const selectedUserIds = ref<number[]>([])
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / query.value.size)))
const allChecked = computed(() => users.value.length > 0 && users.value.every((u) => selectedUserIds.value.includes(u.id)))

const buildParams = (): UserPageQuery => ({
  username: query.value.username || undefined,
  nickname: query.value.nickname || undefined,
  status: query.value.status === 'all' ? undefined : Number(query.value.status),
  page: query.value.page,
  size: query.value.size,
  sortBy: query.value.sortBy,
  sortDir: query.value.sortDir
})

const loadData = async () => {
  loading.value = true
  try {
    const [userRes, roleRes, systemRes, menuRes] = await Promise.all([
      listUsersPage(buildParams()),
      listRoles(),
      listSystemsPage({ page: 1, size: 100 }),
      listMenusPage({ page: 1, size: 500, sortBy: 'sortNo', sortDir: 'asc' })
    ])
    users.value = userRes.data.data.items
    total.value = userRes.data.data.total
    roles.value = roleRes.data.data
    systems.value = systemRes.data.data.items
    menus.value = menuRes.data.data.items
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '加载数据失败'), 'error')
  } finally {
    loading.value = false
  }
}

const loadUsersOnly = async () => {
  loading.value = true
  try {
    const userRes = await listUsersPage(buildParams())
    users.value = userRes.data.data.items
    total.value = userRes.data.data.total
    selectedUserIds.value = selectedUserIds.value.filter((id) => users.value.some((u) => u.id === id))
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '加载用户数据失败'), 'error')
  } finally {
    loading.value = false
  }
}

const openCreateModal = () => {
  createForm.value = {
    username: '',
    nickname: '',
    password: '',
    roleIds: [],
    systemId: systems.value[0]?.id || 1,
    status: 1
  }
  createCheckedMenuIds.value = []
  showCreateModal.value = true
}

const onCreateSystemChange = () => {
  createCheckedMenuIds.value = []
  const allowedRoleIds = new Set(filteredCreateRoles.value.map((r) => r.id))
  createForm.value.roleIds = createForm.value.roleIds.filter((id) => allowedRoleIds.has(id))
}

const onEditSystemChange = () => {
  editCheckedMenuIds.value = []
  if (!editForm.value) return
  const allowedRoleIds = new Set(filteredEditRoles.value.map((r) => r.id))
  editForm.value.roleIds = editForm.value.roleIds.filter((id) => allowedRoleIds.has(id))
}

const buildTree = (items: MenuItem[]) => {
  const dict = new Map<number, MenuTreeNode>()
  const roots: MenuTreeNode[] = []
  for (const item of items) dict.set(item.id, { ...item, children: [] })
  for (const node of dict.values()) {
    const parent = dict.get(node.parentId)
    if (parent && parent.id !== node.id) {
      parent.children.push(node)
    } else {
      roots.push(node)
    }
  }
  const sortTree = (nodes: MenuTreeNode[]) => {
    nodes.sort((a, b) => a.sortNo - b.sortNo)
    nodes.forEach((n) => sortTree(n.children))
  }
  sortTree(roots)
  return roots
}

const createMenuTree = computed(() => {
  if (!createForm.value.systemId) return []
  return buildTree(menus.value.filter((m) => m.systemId === createForm.value.systemId))
})

const editMenuTree = computed(() => {
  if (!editForm.value?.systemId) return []
  return buildTree(menus.value.filter((m) => m.systemId === editForm.value!.systemId))
})

const filteredCreateRoles = computed(() => {
  const systemId = createForm.value.systemId
  if (!systemId) return roles.value
  const systemRoles = roles.value.filter((r) => r.systemId === systemId)
  return systemRoles.length > 0 ? systemRoles : roles.value
})

const filteredEditRoles = computed(() => {
  const systemId = editForm.value?.systemId
  if (!systemId) return roles.value
  const systemRoles = roles.value.filter((r) => r.systemId === systemId)
  return systemRoles.length > 0 ? systemRoles : roles.value
})

const isChecked = (list: number[], id: number) => list.includes(id)

const collectDescendantIds = (node: MenuTreeNode): number[] => {
  const ids = [node.id]
  node.children.forEach((c) => ids.push(...collectDescendantIds(c)))
  return ids
}

const toggleCreateNode = (node: MenuTreeNode, checked: boolean) => {
  const allIds = collectDescendantIds(node)
  const checkedSet = new Set(createCheckedMenuIds.value)
  if (checked) {
    allIds.forEach((id) => checkedSet.add(id))
  } else {
    allIds.forEach((id) => checkedSet.delete(id))
  }
  createCheckedMenuIds.value = Array.from(checkedSet)
}

const toggleEditNode = (node: MenuTreeNode, checked: boolean) => {
  const allIds = collectDescendantIds(node)
  const checkedSet = new Set(editCheckedMenuIds.value)
  if (checked) {
    allIds.forEach((id) => checkedSet.add(id))
  } else {
    allIds.forEach((id) => checkedSet.delete(id))
  }
  editCheckedMenuIds.value = Array.from(checkedSet)
}

const onCreate = async () => {
  loading.value = true
  message.value = ''
  try {
    await createUser({
      username: createForm.value.username,
      nickname: createForm.value.nickname,
      password: createForm.value.password,
      roleIds: createForm.value.roleIds.length > 0 ? createForm.value.roleIds : undefined,
      status: createForm.value.status
    })
    showCreateModal.value = false
    await loadUsersOnly()
    flashMessage('用户新增成功')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '新增用户失败'), 'error')
  } finally {
    loading.value = false
  }
}

const startEdit = (u: UserItem) => {
  editForm.value = {
    id: u.id,
    username: u.username,
    nickname: u.nickname,
    password: '',
    roleIds: u.roleIds || [],
    systemId: systems.value[0]?.id || 1,
    status: u.status
  }
  editCheckedMenuIds.value = []
}

const onUpdate = async () => {
  if (!editForm.value) return
  loading.value = true
  message.value = ''
  try {
    await updateUser(editForm.value.id, {
      username: editForm.value.username,
      nickname: editForm.value.nickname,
      status: editForm.value.status,
      roleIds: editForm.value.roleIds.length > 0 ? editForm.value.roleIds : undefined,
      password: editForm.value.password || undefined
    })
    editForm.value = null
    await loadUsersOnly()
    flashMessage('用户更新成功')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '更新用户失败'), 'error')
  } finally {
    loading.value = false
  }
}

const toggleStatus = async (u: UserItem) => {
  loading.value = true
  message.value = ''
  try {
    await updateUser(u.id, { username: u.username, nickname: u.nickname, status: u.status === 1 ? 0 : 1, roleIds: u.roleIds, password: undefined })
    await loadUsersOnly()
    flashMessage('用户状态已更新')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '更新状态失败'), 'error')
  } finally {
    loading.value = false
  }
}

const toggleOne = (id: number, checked: boolean) => {
  if (checked) {
    if (!selectedUserIds.value.includes(id)) selectedUserIds.value.push(id)
  } else {
    selectedUserIds.value = selectedUserIds.value.filter((x) => x !== id)
  }
}

const toggleAll = (checked: boolean) => {
  selectedUserIds.value = checked ? users.value.map((u) => u.id) : []
}

const batchSetStatus = async (status: 0 | 1) => {
  if (selectedUserIds.value.length === 0) return
  loading.value = true
  message.value = ''
  try {
    const targets = users.value.filter((u) => selectedUserIds.value.includes(u.id))
    await Promise.all(targets.map((u) => updateUser(u.id, { username: u.username, nickname: u.nickname, status, roleId: u.roleId, password: undefined })))
    await loadUsersOnly()
    flashMessage(status === 1 ? '批量启用成功' : '批量禁用成功', 'success')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '批量更新状态失败'), 'error')
  } finally {
    loading.value = false
  }
}

const batchDelete = async () => {
  if (selectedUserIds.value.length === 0) return
  if (!window.confirm(`确认删除已选中的 ${selectedUserIds.value.length} 个用户吗？`)) return
  loading.value = true
  message.value = ''
  try {
    await Promise.all(selectedUserIds.value.map((id) => deleteUser(id)))
    selectedUserIds.value = []
    await loadUsersOnly()
    flashMessage('批量删除成功')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '批量删除失败'), 'error')
  } finally {
    loading.value = false
  }
}

const openDeleteModal = (u: UserItem) => {
  deleteTarget.value = { id: u.id, username: u.username }
}

const removeUserConfirmed = async () => {
  if (!deleteTarget.value) return
  loading.value = true
  message.value = ''
  try {
    await deleteUser(deleteTarget.value.id)
    selectedUserIds.value = selectedUserIds.value.filter((id) => id !== deleteTarget.value!.id)
    if (editForm.value?.id === deleteTarget.value.id) editForm.value = null
    deleteTarget.value = null
    await loadUsersOnly()
    flashMessage('用户删除成功')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '删除用户失败'), 'error')
  } finally {
    loading.value = false
  }
}

const goPage = (target: number) => {
  if (target < 1 || target > totalPages.value) return
  query.value.page = target
  loadUsersOnly()
}

const toggleSort = (field: 'id' | 'username' | 'nickname' | 'status') => {
  if (query.value.sortBy === field) {
    query.value.sortDir = query.value.sortDir === 'asc' ? 'desc' : 'asc'
  } else {
    query.value.sortBy = field
    query.value.sortDir = 'asc'
  }
  query.value.page = 1
  loadUsersOnly()
}

watch(
  () => [query.value.username, query.value.nickname, query.value.status, query.value.size],
  () => {
    query.value.page = 1
    window.clearTimeout(debounceTimer)
    debounceTimer = window.setTimeout(() => {
      loadUsersOnly()
    }, 350)
  }
)

const triggerImport = () => {
  fileInputRef.value?.click()
}

const onFileSelected = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return

  loading.value = true
  message.value = ''

  try {
    const buffer = await file.arrayBuffer()
    const wb = XLSX.read(buffer, { type: 'array' })
    const ws = wb.Sheets[wb.SheetNames[0]]
    const rows = XLSX.utils.sheet_to_json<UserImportRow>(ws, { defval: '' })

    if (rows.length === 0) {
      flashMessage('导入文件没有可用数据', 'error')
      return
    }

    let created = 0
    let updated = 0
    let skipped = 0
    const existedUsernames: string[] = []

    const existingMap = new Map(users.value.map((u) => [u.username, u]))

    for (const row of rows) {
      if (!row.username || !row.nickname) {
        skipped += 1
        continue
      }
      const username = String(row.username).trim()
      const nickname = String(row.nickname).trim()
      const status = Number(row.status ?? 1) === 0 ? 0 : 1
      const roleIdRaw = row.roleId === '' || row.roleId == null ? null : Number(row.roleId)
      const roleId = Number.isFinite(roleIdRaw as number) ? (roleIdRaw as number) : null

      const existing = existingMap.get(username)
      if (existing) {
        await updateUser(existing.id, { username, nickname, status, roleId, password: undefined })
        updated += 1
        existedUsernames.push(username)
      } else {
        const password = row.password ? String(row.password) : '123456'
        await createUser({ username, nickname, password, status, roleId })
        created += 1
      }
    }

    await loadUsersOnly()

    const existedTip =
      existedUsernames.length > 0
        ? `；已存在并更新：${existedUsernames.slice(0, 8).join('、')}${existedUsernames.length > 8 ? ` 等 ${existedUsernames.length} 个` : ''}`
        : ''

    flashMessage(`导入完成：新增 ${created}，更新 ${updated}，跳过 ${skipped}${existedTip}`, 'success')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '导入失败，请检查列名 username/nickname/password/roleId/status'), 'error')
  } finally {
    loading.value = false
    if (input) input.value = ''
  }
}

const exportUsers = () => {
  const rows = users.value.map((u) => ({
    id: u.id,
    username: u.username,
    nickname: u.nickname,
    roleIds: (u.roleIds || []).join(','),
    roleName: u.roleName,
    status: u.status
  }))
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'users')
  XLSX.writeFile(wb, `users-${Date.now()}.xlsx`)
  flashMessage('用户已导出为 Excel')
}

const downloadImportTemplate = () => {
  const rows = [{ username: 'demo_user', nickname: '示例用户', password: '123456', roleId: 1, status: 1 }]
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'user-import-template')
  XLSX.writeFile(wb, 'user-import-template.xlsx')
  flashMessage('模板下载成功')
}

let tipTimer: number | undefined
const messageQueue = ref<Array<{ text: string; type: 'success' | 'error' }>>([])
const showingToast = ref(false)

const showNextToast = () => {
  if (showingToast.value || messageQueue.value.length === 0) return

  const next = messageQueue.value.shift()
  if (!next) return

  showingToast.value = true
  messageType.value = next.type
  message.value = next.text

  window.clearTimeout(tipTimer)
  tipTimer = window.setTimeout(() => {
    closeToast()
  }, 3000)
}

const closeToast = () => {
  window.clearTimeout(tipTimer)
  message.value = ''
  showingToast.value = false
  window.setTimeout(() => {
    showNextToast()
  }, 180)
}

const flashMessage = (text: string, type: 'success' | 'error' = 'success') => {
  messageQueue.value.push({ text, type })
  showNextToast()
}

onMounted(loadData)
</script>

<style scoped>
.user-page {
  padding: 16px;
  display: grid;
  gap: 14px;
  background: #f5f7fb;
}
.page-header { display: flex; justify-content: space-between; align-items: center; gap: 12px; background: #fff; border: 1px solid #e7ecf3; border-radius: 8px; padding: 14px 16px; }
.header-actions { display: flex; gap: 8px; flex-wrap: wrap; }
.hidden-input { display: none; }
.import-tip { margin: 0; color: #64748b; font-size: 12px; }
.page-header h2 { margin: 0; font-size: 28px; }
.page-header p { margin: 6px 0 0; color: #6b7280; font-size: 13px; }
.toolbar { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
.batch-bar { display: flex; align-items: center; gap: 8px; color: #6b7280; font-size: 13px; }
input, select { border: 1px solid #dbe3ef; border-radius: 6px; height: 36px; padding: 0 10px; font-size: 13px; outline: none; background: #fff; }
.ui-check { width: 16px; height: 16px; accent-color: #3b82f6; cursor: pointer; }
input:focus, select:focus { border-color: #3b82f6; box-shadow: 0 0 0 2px rgba(59,130,246,.16); }
.table-wrap { overflow: auto; background: #fff; border: 1px solid #e7ecf3; border-radius: 8px; }
table { width: 100%; border-collapse: collapse; }
th, td { border: 1px solid #e7ecf3; padding: 10px; font-size: 13px; text-align: left; white-space: nowrap; }
th { background: #f8fafc; cursor: pointer; }
th:hover { background: #eff6ff; }
.selected { background: #eff6ff; }
.ops { display: flex; gap: 8px; }
.empty { text-align: center; color: #6b7280; }
undefined
.toast-success {
  background: #ecfdf5;
  color: #065f46;
  border-color: #a7f3d0;
}

.toast-error {
  background: #fef2f2;
  color: #991b1b;
  border-color: #fecaca;
}

.toast-icon {
  width: 20px;
  height: 20px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  flex-shrink: 0;
}

.toast-success .toast-icon {
  background: #d1fae5;
  color: #065f46;
}

.toast-error .toast-icon {
  background: #fee2e2;
  color: #991b1b;
}

.toast-text {
  flex: 1;
  min-width: 0;
  word-break: break-word;
}

.toast-close {
  border: none;
  background: transparent;
  color: inherit;
  font-size: 16px;
  width: 24px;
  height: 24px;
  border-radius: 6px;
  cursor: pointer;
  flex-shrink: 0;
}

.toast-close:hover {
  background: rgba(15, 23, 42, 0.08);
}

.toast-fade-enter-active,
.toast-fade-leave-active {
  transition: all 0.2s ease;
}

.toast-fade-enter-from,
.toast-fade-leave-to {
  opacity: 0;
  transform: translate(-50%, -8px);
}
.pager { display: flex; justify-content: flex-end; align-items: center; gap: 12px; color: #6b7280; }
.tag { display: inline-flex; align-items: center; justify-content: center; min-width: 52px; height: 24px; border-radius: 12px; font-size: 12px; }
.tag-enable { background: #dcfce7; color: #166534; }
.tag-disable { background: #fee2e2; color: #991b1b; }
.btn { border: none; border-radius: 6px; height: 36px; padding: 0 14px; cursor: pointer; font-size: 13px; }
.btn-primary { background: #2563eb; color: #fff; }
.btn-ghost { border: 1px solid #dbe3ef; background: #fff; color: #374151; }
.btn-small { height: 30px; padding: 0 10px; }
.btn-edit { background: #3b82f6; color: #fff; }
.btn-info { background: #0ea5e9; color: #fff; }
.btn-danger { background: #ef4444; color: #fff; }
.btn:disabled { opacity: .6; cursor: not-allowed; }
.modal-mask { position: fixed; inset: 0; background: rgba(0,0,0,.45); display: grid; place-items: center; z-index: 1000; }
.modal-card { width: min(680px, calc(100vw - 24px)); background: #fff; border-radius: 10px; box-shadow: 0 18px 44px rgba(15,23,42,.22); }
.modal-header { display: flex; justify-content: space-between; align-items: center; padding: 14px 16px; border-bottom: 1px solid #e7ecf3; }
.modal-header h3 { margin: 0; font-size: 17px; font-weight: 600; color: #111827; }
.icon-close { border: none; background: transparent; font-size: 20px; cursor: pointer; color: #6b7280; }
.modal-form { padding: 16px; display: grid; gap: 12px; }
.modal-form label { display: grid; gap: 6px; }
.modal-form span { font-size: 12px; color: #6b7280; }
.modal-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 8px; }
.confirm-card { width: min(440px, calc(100vw - 24px)); background: #fff; border-radius: 10px; box-shadow: 0 18px 44px rgba(15,23,42,.22); padding: 20px; }
.confirm-card h3 { margin: 0 0 10px; font-size: 18px; color: #111827; }
.confirm-card p { margin: 0; color: #4b5563; line-height: 1.6; }
.checkbox-group { display: flex; flex-wrap: wrap; gap: 8px; padding: 8px 0; }
.checkbox-label { display: flex; align-items: center; gap: 6px; cursor: pointer; font-size: 13px; }
.perm-tree-wrapper { max-height: 300px; overflow-y: auto; padding: 8px; background: #f9fafb; border-radius: 6px; }
.perm-count { margin: 0 0 8px; font-size: 12px; color: #6b7280; }
.perm-empty { padding: 20px; text-align: center; color: #9ca3af; font-size: 13px; }
.perm-tree, .perm-children { margin: 0; padding: 0; list-style: none; }
.perm-tree > li, .perm-children > li { margin: 4px 0; }
.perm-children { margin-left: 18px; padding-left: 10px; border-left: 1px solid #e5e7eb; }
.perm-tree label, .perm-children label { display: inline-flex; align-items: center; gap: 6px; font-size: 14px; color: #374151; line-height: 1.45; }
.uniform-tree > li { margin: 8px 0; }
.uniform-tree label { padding: 6px 8px; border-radius: 4px; transition: background 0.15s; }
.uniform-tree label:hover { background: #f3f4f6; }
.uniform-tree .perm-children > li { margin: 6px 0; }
@media (max-width: 980px) { .toolbar { grid-template-columns: 1fr; } }
</style>
