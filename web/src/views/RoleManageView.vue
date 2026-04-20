<template>
  <section class="page role-page">
    <header class="page-header">
      <div>
        <h2>角色管理</h2>
        <p>维护角色信息与菜单权限分配。</p>
      </div>
      <div class="header-actions">
        <button class="btn btn-ghost" :disabled="loading" @click="loadRoles">刷新数据</button>
        <button class="btn btn-ghost" :disabled="loading" @click="triggerImport">批量导入</button>
        <button class="btn btn-ghost" :disabled="loading" @click="downloadImportTemplate">下载模板</button>
        <button class="btn btn-ghost" :disabled="loading || roles.length === 0" @click="exportRoles">批量导出</button>
        <button class="btn btn-primary" :disabled="loading" @click="openCreateModal">新增角色</button>
        <input ref="fileInputRef" type="file" accept=".xlsx,.xls,.csv" class="hidden-input" @change="onFileSelected" />
      </div>
    </header>

    <div class="toolbar">
      <input v-model.trim="query.roleCode" placeholder="按编码搜索" />
      <input v-model.trim="query.roleName" placeholder="按名称搜索" />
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

    <p v-if="message" :class="['msg', messageType === 'success' ? 'msg-success' : 'msg-error']">{{ message }}</p>

    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th @click="toggleSort('id')">ID</th>
            <th @click="toggleSort('roleCode')">角色编码</th>
            <th @click="toggleSort('roleName')">角色名称</th>
            <th @click="toggleSort('status')">状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in roles" :key="r.id">
            <td>{{ r.id }}</td>
            <td>{{ r.roleCode }}</td>
            <td>{{ r.roleName }}</td>
            <td>
              <span :class="['tag', r.status === 1 ? 'tag-enable' : 'tag-disable']">
                {{ r.status === 1 ? '启用' : '禁用' }}
              </span>
            </td>
            <td class="ops">
              <button class="btn btn-small btn-edit" @click="startEdit(r)">编辑</button>
              <button class="btn btn-small btn-info" @click="toggleStatus(r)">{{ r.status === 1 ? '禁用' : '启用' }}</button>
              <button class="btn btn-small btn-danger" @click="openDeleteModal(r)">删除</button>
            </td>
          </tr>
          <tr v-if="roles.length === 0">
            <td colspan="5" class="empty">暂无角色数据</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="pager">
      <button class="btn btn-ghost" @click="goPage(query.page - 1)" :disabled="query.page <= 1">上一页</button>
      <span>第 {{ query.page }} / {{ totalPages }} 页，共 {{ total }} 条</span>
      <button class="btn btn-ghost" @click="goPage(query.page + 1)" :disabled="query.page >= totalPages">下一页</button>
    </div>

    <section v-if="showCreateModal" class="modal-mask" @click.self="closeCreateModal">
      <article class="modal-card">
        <header class="modal-header">
          <h3>新增角色</h3>
          <button class="icon-close" type="button" @click="closeCreateModal">×</button>
        </header>

        <form class="modal-form" @submit.prevent="onCreate">
          <label>
            <span>角色编码</span>
            <input v-model.trim="createForm.roleCode" placeholder="例如 ROLE_ADMIN" required />
          </label>
          <label>
            <span>角色名称</span>
            <input v-model.trim="createForm.roleName" placeholder="例如 系统管理员" required />
          </label>
          <label>
            <span>状态</span>
            <select v-model.number="createForm.status">
              <option :value="1">启用</option>
              <option :value="0">禁用</option>
            </select>
          </label>
          <label>
            <span>分配系统</span>
            <select v-model.number="createSelectedSystemId" required>
              <option v-for="s in systems" :key="s.id" :value="s.id">{{ s.systemName }} ({{ s.systemCode }})</option>
            </select>
          </label>

          <div class="perm-panel compact">
            <div class="perm-layout">
              <div class="perm-side-title">菜单权限</div>
              <div class="perm-content">
                <p class="perm-count">已选择 {{ createCheckedMenuIds.length }} 项</p>
                <div v-if="createMenuTree.length === 0" class="perm-empty">请先选择系统后分配菜单权限</div>
                <ul v-else class="perm-tree compact-tree">
                  <li v-for="n1 in createMenuTree" :key="n1.id">
                    <label><input type="checkbox" class="ui-check" :checked="isChecked(createCheckedMenuIds, n1.id)" @change="toggleNodeForCreate(n1, ($event.target as HTMLInputElement).checked)" /><span>{{ n1.name }}</span></label>
                    <ul v-if="n1.children.length" class="perm-children">
                      <li v-for="n2 in n1.children" :key="n2.id">
                        <label><input type="checkbox" class="ui-check" :checked="isChecked(createCheckedMenuIds, n2.id)" @change="toggleNodeForCreate(n2, ($event.target as HTMLInputElement).checked)" /><span>{{ n2.name }}</span></label>
                        <ul v-if="n2.children.length" class="perm-children">
                          <li v-for="n3 in n2.children" :key="n3.id">
                            <label><input type="checkbox" class="ui-check" :checked="isChecked(createCheckedMenuIds, n3.id)" @change="toggleNodeForCreate(n3, ($event.target as HTMLInputElement).checked)" /><span>{{ n3.name }}</span></label>
                          </li>
                        </ul>
                      </li>
                    </ul>
                  </li>
                </ul>
              </div>
            </div>
          </div>

          <div class="modal-actions">
            <button class="btn btn-primary" type="submit" :disabled="loading">保存</button>
            <button class="btn btn-ghost" type="button" @click="closeCreateModal">取消</button>
          </div>
        </form>
      </article>
    </section>

    <section v-if="editForm" class="modal-mask" @click.self="editForm = null">
      <article class="modal-card">
        <header class="modal-header">
          <h3>编辑角色 #{{ editForm.id }}</h3>
          <button class="icon-close" type="button" @click="editForm = null">×</button>
        </header>

        <form class="modal-form" @submit.prevent="onUpdate">
          <label>
            <span>角色编码</span>
            <input v-model.trim="editForm.roleCode" required />
          </label>
          <label>
            <span>角色名称</span>
            <input v-model.trim="editForm.roleName" required />
          </label>
          <label>
            <span>状态</span>
            <select v-model.number="editForm.status">
              <option :value="1">启用</option>
              <option :value="0">禁用</option>
            </select>
          </label>
          <label>
            <span>分配系统</span>
            <select v-model.number="editSelectedSystemId" required>
              <option v-for="s in systems" :key="s.id" :value="s.id">{{ s.systemName }} ({{ s.systemCode }})</option>
            </select>
          </label>

          <div class="perm-panel">
            <div class="perm-title">菜单权限（手动分配）</div>
            <p class="perm-count">已选择 {{ editCheckedMenuIds.length }} 项</p>
            <div v-if="editMenuTree.length === 0" class="perm-empty">请先选择系统后分配菜单权限</div>
            <ul v-else class="perm-tree compact-tree">
              <li v-for="n1 in editMenuTree" :key="n1.id">
                <label><input type="checkbox" class="ui-check" :checked="isChecked(editCheckedMenuIds, n1.id)" @change="toggleNodeForEdit(n1, ($event.target as HTMLInputElement).checked)" /><span>{{ n1.name }}</span></label>
                <ul v-if="n1.children.length" class="perm-children">
                  <li v-for="n2 in n1.children" :key="n2.id">
                    <label><input type="checkbox" class="ui-check" :checked="isChecked(editCheckedMenuIds, n2.id)" @change="toggleNodeForEdit(n2, ($event.target as HTMLInputElement).checked)" /><span>{{ n2.name }}</span></label>
                    <ul v-if="n2.children.length" class="perm-children">
                      <li v-for="n3 in n2.children" :key="n3.id">
                        <label><input type="checkbox" class="ui-check" :checked="isChecked(editCheckedMenuIds, n3.id)" @change="toggleNodeForEdit(n3, ($event.target as HTMLInputElement).checked)" /><span>{{ n3.name }}</span></label>
                      </li>
                    </ul>
                  </li>
                </ul>
              </li>
            </ul>
          </div>

          <div class="modal-actions">
            <button class="btn btn-primary" type="submit" :disabled="loading">保存修改</button>
            <button class="btn btn-ghost" type="button" @click="editForm = null">取消</button>
          </div>
        </form>
      </article>
    </section>

    <section v-if="deleteTarget" class="modal-mask" @click.self="deleteTarget = null">
      <article class="confirm-card">
        <h3>删除角色</h3>
        <p>确认删除角色“{{ deleteTarget.roleName }}”吗？该操作不可恢复。</p>
        <div class="modal-actions">
          <button class="btn btn-danger" :disabled="loading" @click="removeRoleConfirmed">确认删除</button>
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
  createRole,
  deleteRole,
  getApiErrorMessage,
  getRoleMenuIdsBySystem,
  listMenusPage,
  listRolesPage,
  listSystemsPage,
  updateRole,
  type MenuItem,
  type RoleItem,
  type RolePageQuery,
  type SystemItem
} from '../api/admin'

type MenuTreeNode = MenuItem & { children: MenuTreeNode[] }

const roles = ref<RoleItem[]>([])
const menus = ref<MenuItem[]>([])
const systems = ref<SystemItem[]>([])
const loading = ref(false)
const message = ref('')
const messageType = ref<'success' | 'error'>('success')
const total = ref(0)
let debounceTimer: number | undefined
const fileInputRef = ref<HTMLInputElement | null>(null)

type RoleImportRow = {
  roleCode?: string
  roleName?: string
  status?: number | string
}

const showCreateModal = ref(false)
const createForm = ref({ roleCode: '', roleName: '', status: 1 })
const editForm = ref<null | { id: number; roleCode: string; roleName: string; status: number }>(null)
const deleteTarget = ref<null | { id: number; roleName: string }>(null)

const createCheckedMenuIds = ref<number[]>([])
const editCheckedMenuIds = ref<number[]>([])
const createSelectedSystemId = ref<number | undefined>(undefined)
const editSelectedSystemId = ref<number | undefined>(undefined)

const query = ref<Required<RolePageQuery> & { status: 'all' | '1' | '0' }>({
  roleCode: '', roleName: '', status: 'all', page: 1, size: 10, sortBy: 'id', sortDir: 'asc'
})

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / query.value.size)))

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
  if (!createSelectedSystemId.value) return []
  return buildTree(menus.value.filter((m) => m.systemId === createSelectedSystemId.value))
})

const editMenuTree = computed(() => {
  if (!editSelectedSystemId.value) return []
  return buildTree(menus.value.filter((m) => m.systemId === editSelectedSystemId.value))
})

const collectDescendantIds = (node: MenuTreeNode): number[] => {
  const ids = [node.id]
  node.children.forEach((c) => ids.push(...collectDescendantIds(c)))
  return ids
}

const isChecked = (list: number[], id: number) => list.includes(id)

const toggleNode = (listRef: { value: number[] }, node: MenuTreeNode, checked: boolean) => {
  const allIds = collectDescendantIds(node)
  const checkedSet = new Set(listRef.value)
  if (checked) {
    allIds.forEach((id) => checkedSet.add(id))
  } else {
    allIds.forEach((id) => checkedSet.delete(id))
  }
  listRef.value = Array.from(checkedSet)
}

const toggleNodeForCreate = (node: MenuTreeNode, checked: boolean) => toggleNode(createCheckedMenuIds, node, checked)
const toggleNodeForEdit = (node: MenuTreeNode, checked: boolean) => toggleNode(editCheckedMenuIds, node, checked)

watch(editSelectedSystemId, async (systemId) => {
  if (!systemId || !editForm.value) {
    editCheckedMenuIds.value = []
    return
  }
  try {
    const res = await getRoleMenuIdsBySystem(editForm.value.id, systemId)
    editCheckedMenuIds.value = res.data.data
  } catch {
    editCheckedMenuIds.value = []
  }
})

const openCreateModal = () => {
  createForm.value = { roleCode: '', roleName: '', status: 1 }
  createSelectedSystemId.value = systems.value[0]?.id
  createCheckedMenuIds.value = []
  showCreateModal.value = true
}

const closeCreateModal = () => {
  showCreateModal.value = false
}

const openDeleteModal = (role: RoleItem) => {
  deleteTarget.value = { id: role.id, roleName: role.roleName }
}

const buildParams = (): RolePageQuery => ({
  roleCode: query.value.roleCode || undefined,
  roleName: query.value.roleName || undefined,
  status: query.value.status === 'all' ? undefined : Number(query.value.status),
  page: query.value.page,
  size: query.value.size,
  sortBy: query.value.sortBy,
  sortDir: query.value.sortDir
})

const loadRoles = async () => {
  loading.value = true
  try {
    const res = await listRolesPage(buildParams())
    roles.value = res.data.data.items
    total.value = res.data.data.total
  } catch (error) {
flashMessage(getApiErrorMessage(error, '加载角色数据失败'), 'error')
  } finally {
    loading.value = false
  }
}

const loadMenusForPermission = async () => {
  try {
    const [menuRes, systemRes] = await Promise.all([
      listMenusPage({ page: 1, size: 500, sortBy: 'sortNo', sortDir: 'asc' }),
      listSystemsPage({ page: 1, size: 200, sortBy: 'id', sortDir: 'asc' })
    ])
    menus.value = menuRes.data.data.items
    systems.value = systemRes.data.data.items
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '加载菜单权限树失败'), 'error')
  }
}

const onCreate = async () => {
  loading.value = true
  message.value = ''
  try {
    await createRole({
      ...createForm.value,
      systemId: createSelectedSystemId.value,
      menuIds: createCheckedMenuIds.value
    })
    showCreateModal.value = false
    await loadRoles()
    flashMessage('新增成功（已手动分配菜单权限）')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '新增角色失败'), 'error')
  } finally {
    loading.value = false
  }
}

const startEdit = async (r: RoleItem) => {
  editForm.value = { id: r.id, roleCode: r.roleCode, roleName: r.roleName, status: r.status }
  editSelectedSystemId.value = systems.value[0]?.id
  editCheckedMenuIds.value = []

  if (!editSelectedSystemId.value) return
  try {
    const res = await getRoleMenuIdsBySystem(r.id, editSelectedSystemId.value)
    editCheckedMenuIds.value = res.data.data
  } catch {
    editCheckedMenuIds.value = []
  }
}

const onUpdate = async () => {
  if (!editForm.value) return
  loading.value = true
  message.value = ''
  try {
    await updateRole(editForm.value.id, {
      roleCode: editForm.value.roleCode,
      roleName: editForm.value.roleName,
      status: editForm.value.status,
      systemId: editSelectedSystemId.value,
      menuIds: editCheckedMenuIds.value
    })
    editForm.value = null
    await loadRoles()
    flashMessage('更新成功（权限已保存）')
  } catch (error) {
    flashMessage(getApiErrorMessage(error, '更新角色失败'), 'error')
  } finally {
    loading.value = false
  }
}

const toggleStatus = async (r: RoleItem) => {
  loading.value = true
  message.value = ''
  try {
    await updateRole(r.id, {
      roleCode: r.roleCode,
      roleName: r.roleName,
      status: r.status === 1 ? 0 : 1
    })
    await loadRoles()
    message.value = '状态已更新'
  } catch (error) {
    message.value = getApiErrorMessage(error, '更新状态失败')
  } finally {
    loading.value = false
  }
}

const removeRoleConfirmed = async () => {
  if (!deleteTarget.value) return
  loading.value = true
  message.value = ''
  try {
    await deleteRole(deleteTarget.value.id)
    if (editForm.value?.id === deleteTarget.value.id) editForm.value = null
    deleteTarget.value = null
    await loadRoles()
    message.value = '删除成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '删除角色失败')
  } finally {
    loading.value = false
  }
}

const goPage = (target: number) => {
  if (target < 1 || target > totalPages.value) return
  query.value.page = target
  loadRoles()
}

const toggleSort = (field: 'id' | 'roleCode' | 'roleName' | 'status') => {
  if (query.value.sortBy === field) {
    query.value.sortDir = query.value.sortDir === 'asc' ? 'desc' : 'asc'
  } else {
    query.value.sortBy = field
    query.value.sortDir = 'asc'
  }
  query.value.page = 1
  loadRoles()
}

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
    const fileBuffer = await file.arrayBuffer()
    const wb = XLSX.read(fileBuffer, { type: 'array' })
    const ws = wb.Sheets[wb.SheetNames[0]]
    const rows = XLSX.utils.sheet_to_json<RoleImportRow>(ws, { defval: '' })

    if (rows.length === 0) {
      message.value = '导入文件没有可用数据'
      return
    }

    const allRes = await listRolesPage({ page: 1, size: 1000 })
    const existingByCode = new Map(allRes.data.data.items.map((r) => [r.roleCode, r]))

    let created = 0
    let updated = 0
    let skipped = 0

    for (const row of rows) {
      if (!row.roleCode || !row.roleName) {
        skipped += 1
        continue
      }
      const payload = {
        roleCode: String(row.roleCode).trim(),
        roleName: String(row.roleName).trim(),
        status: Number(row.status ?? 1) === 0 ? 0 : 1
      }
      const existing = existingByCode.get(payload.roleCode)
      if (existing) {
        await updateRole(existing.id, payload)
        updated += 1
      } else {
        await createRole(payload)
        created += 1
      }
    }

    await loadRoles()
    message.value = `导入完成：新增 ${created}，更新 ${updated}，跳过 ${skipped}`
  } catch (error) {
    message.value = getApiErrorMessage(error, '导入失败，请检查列名 roleCode/roleName/status')
  } finally {
    loading.value = false
    input.value = ''
  }
}

const exportRoles = () => {
  const rows = roles.value.map((r) => ({
    id: r.id,
    roleCode: r.roleCode,
    roleName: r.roleName,
    status: r.status
  }))
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'roles')
  XLSX.writeFile(wb, `roles-${Date.now()}.xlsx`)
  flashMessage('角色已导出为 Excel')
}

const downloadImportTemplate = () => {
  const rows = [{ roleCode: 'ROLE_EXAMPLE', roleName: '示例角色', status: 1 }]
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'role-import-template')
  XLSX.writeFile(wb, 'role-import-template.xlsx')
  flashMessage('模板下载成功')
}

const flashMessage = (text: string, type: 'success' | 'error' = 'success') => {
  messageType.value = type
  message.value = text
  window.clearTimeout(debounceTimer)
  debounceTimer = window.setTimeout(() => {
    message.value = ''
  }, 3000)
}

watch(
  () => [query.value.roleCode, query.value.roleName, query.value.status, query.value.size],
  () => {
    query.value.page = 1
    window.clearTimeout(debounceTimer)
    debounceTimer = window.setTimeout(() => {
      loadRoles()
    }, 350)
  }
)

onMounted(async () => {
  await Promise.all([loadRoles(), loadMenusForPermission()])
})
</script>

<style scoped>
.role-page {
  padding: 16px;
  display: grid;
  gap: 14px;
  background: #f5f7fb;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e7ecf3;
  padding: 14px 16px;
  gap: 12px;
}

.header-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.hidden-input {
  display: none;
}

.page-header h2 {
  margin: 0;
  font-size: 28px;
}

.page-header p {
  margin: 6px 0 0;
  color: #6b7280;
  font-size: 13px;
}

.toolbar {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

input,
select {
  border: 1px solid #dbe3ef;
  border-radius: 6px;
  height: 36px;
  padding: 0 10px;
  font-size: 13px;
  outline: none;
  background: #fff;
}

input:focus,
select:focus {
  border-color: #3b82f6;
  box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.16);
}

.table-wrap {
  background: #fff;
  border: 1px solid #e7ecf3;
  border-radius: 8px;
  overflow: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
}

th,
td {
  border: 1px solid #e7ecf3;
  padding: 10px;
  font-size: 13px;
  text-align: left;
  white-space: nowrap;
}

th {
  background: #f8fafc;
  color: #111827;
  cursor: pointer;
  user-select: none;
}

th:hover {
  background: #eff6ff;
}

.ops {
  display: flex;
  gap: 8px;
}

.empty {
  text-align: center;
  color: #6b7280;
}

.msg {
  margin: 0;
  color: #0f766e;
  font-size: 13px;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  color: #6b7280;
}

.tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 52px;
  height: 24px;
  border-radius: 12px;
  font-size: 12px;
}

.tag-enable {
  background: #dcfce7;
  color: #166534;
}

.tag-disable {
  background: #fee2e2;
  color: #991b1b;
}

.btn {
  border: none;
  border-radius: 6px;
  height: 36px;
  padding: 0 14px;
  cursor: pointer;
  font-size: 13px;
}

.btn-primary {
  background: #2563eb;
  color: #fff;
}

.btn-ghost {
  border: 1px solid #dbe3ef;
  background: #fff;
  color: #374151;
}

.btn-small {
  height: 30px;
  padding: 0 10px;
}

.btn-edit {
  background: #3b82f6;
  color: #fff;
}

.btn-info {
  background: #0ea5e9;
  color: #fff;
}

.btn-danger {
  background: #ef4444;
  color: #fff;
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  display: grid;
  place-items: center;
  z-index: 1000;
}

.modal-card {
  width: min(760px, calc(100vw - 24px));
  max-height: calc(100vh - 32px);
  overflow: auto;
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 18px 44px rgba(15, 23, 42, 0.22);
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid #e7ecf3;
}

.modal-header h3 {
  margin: 0;
  font-size: 17px;
  font-weight: 600;
  color: #111827;
}

.icon-close {
  border: none;
  background: transparent;
  font-size: 20px;
  cursor: pointer;
  color: #6b7280;
}

.modal-form {
  padding: 16px;
  display: grid;
  gap: 12px;
}

.modal-form label {
  display: grid;
  gap: 6px;
}

.modal-form span {
  font-size: 12px;
  color: #6b7280;
}

.perm-layout {
  display: grid;
  grid-template-columns: 84px 1fr;
  align-items: start;
  gap: 10px;
}

.perm-side-title {
  font-size: 14px;
  color: #374151;
  font-weight: 500;
  padding-top: 3px;
}

.perm-content {
  min-height: 120px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 8px;
}

.perm-panel {
  margin-top: 4px;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  padding: 10px 12px;
  background: #f9fafb;
}

.perm-title {
  font-weight: 600;
  margin-bottom: 4px;
}

.perm-count {
  margin: 0 0 8px;
  font-size: 12px;
  color: #6b7280;
}

.perm-empty {
  color: #6b7280;
  font-size: 13px;
}

.perm-tree,
.perm-children {
  margin: 0;
  padding: 0;
  list-style: none;
}

.perm-tree > li,
.perm-children > li {
  margin: 4px 0;
}

.perm-children {
  margin-left: 18px;
  padding-left: 10px;
  border-left: 1px solid #e5e7eb;
}

.perm-tree label,
.perm-children label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: #374151;
  line-height: 1.45;
}

.ui-check {
  width: 16px;
  height: 16px;
  accent-color: #3b82f6;
  cursor: pointer;
}

.compact-tree span {
  white-space: nowrap;
}

.confirm-card {
  width: min(440px, calc(100vw - 24px));
  background: #fff;
  border-radius: 10px;
  box-shadow: 0 18px 44px rgba(15, 23, 42, 0.22);
  padding: 20px;
}

.confirm-card h3 {
  margin: 0 0 10px;
  font-size: 18px;
  color: #111827;
}

.confirm-card p {
  margin: 0;
  color: #4b5563;
  line-height: 1.6;
}

@media (max-width: 980px) {
  .toolbar {
    grid-template-columns: 1fr;
  }

  .perm-layout {
    grid-template-columns: 1fr;
    gap: 6px;
  }

  .perm-side-title {
    padding-top: 0;
  }
}
</style>
