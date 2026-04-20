<template>
  <section class="menu-page">
    <header class="page-header">
      <div>
        <h2>菜单管理</h2>
        <p>维护系统菜单信息、可见性及排序。</p>
      </div>
      <div class="header-actions">
        <button class="btn btn-ghost" :disabled="loading" @click="loadData">刷新数据</button>
        <button class="btn btn-ghost" :disabled="loading" @click="triggerImport">批量导入</button>
        <button class="btn btn-ghost" :disabled="loading" @click="downloadImportTemplate">下载模板</button>
        <button class="btn btn-ghost" :disabled="loading || menus.length === 0" @click="exportMenus">批量导出</button>
        <button class="btn btn-primary" :disabled="loading" @click="openCreate">新增菜单</button>
        <input ref="fileInputRef" type="file" accept=".xlsx,.xls,.csv" class="hidden-input" @change="onFileSelected" />
      </div>
    </header>

    <div class="toolbar">
      <select v-model.number="query.systemId">
        <option v-for="s in systems" :key="s.id" :value="s.id">{{ s.systemName }}({{ s.systemCode }})</option>
      </select>
      <input v-model.trim="query.menuName" placeholder="按菜单名称搜索" />
      <select v-model="query.visibleStr">
        <option value="all">全部状态</option>
        <option value="1">显示</option>
        <option value="0">隐藏</option>
      </select>
      <select v-model.number="query.size">
        <option :value="10">10 条/页</option>
        <option :value="20">20 条/页</option>
        <option :value="50">50 条/页</option>
      </select>
    </div>

    <div class="batch-bar">
      <button class="btn btn-ghost" :disabled="selectedMenuIds.length !== 1 || loading" @click="openEditBySelected">编辑选中</button>
      <button class="btn btn-danger" :disabled="selectedMenuIds.length === 0 || loading" @click="removeSelected">批量删除</button>
      <span>已选 {{ selectedMenuIds.length }} 项</span>
    </div>

    <p v-if="message" :class="['msg', messageType === 'success' ? 'msg-success' : 'msg-error']">{{ message }}</p>

    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th style="width:44px;"><input type="checkbox" class="ui-check" :checked="allChecked" @change="toggleAll(($event.target as HTMLInputElement).checked)" /></th>
            <th @click="toggleSort('id')">ID</th>
            <th>系统</th>
            <th @click="toggleSort('path')">路径</th>
            <th @click="toggleSort('name')">名称</th>
            <th>组件</th>
            <th @click="toggleSort('visible')">可见</th>
            <th @click="toggleSort('sortNo')">排序</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="m in menus" :key="m.id" :class="{ selected: selectedMenuIds.includes(m.id) }">
            <td><input type="checkbox" class="ui-check" :checked="selectedMenuIds.includes(m.id)" @change="toggleRowSelection(m.id, ($event.target as HTMLInputElement).checked)" /></td>
            <td>{{ m.id }}</td>
            <td>{{ m.systemName }}({{ m.systemCode }})</td>
            <td>{{ m.path }}</td>
            <td>{{ m.name }}</td>
            <td>{{ m.component }}</td>
            <td><span :class="['tag', m.visible === 1 ? 'tag-enable' : 'tag-disable']">{{ m.visible === 1 ? '显示' : '隐藏' }}</span></td>
            <td>{{ m.sortNo }}</td>
            <td class="ops">
              <button class="btn btn-small btn-edit" @click="openEdit(m)">编辑</button>
              <button class="btn btn-small btn-danger" @click="removeMenu(m.id)">删除</button>
            </td>
          </tr>
          <tr v-if="menus.length === 0"><td colspan="9" class="empty">暂无菜单数据</td></tr>
        </tbody>
      </table>
    </div>

    <div class="pager">
      <button class="btn btn-ghost" @click="goPage(query.page - 1)" :disabled="query.page <= 1">上一页</button>
      <span>第 {{ query.page }} / {{ totalPages }} 页，共 {{ total }} 条</span>
      <button class="btn btn-ghost" @click="goPage(query.page + 1)" :disabled="query.page >= totalPages">下一页</button>
    </div>

    <section v-if="dialogVisible" class="modal-mask" @click.self="closeDialog">
      <article class="modal-card">
        <header class="modal-header">
          <h3>{{ dialogMode === 'create' ? '新增菜单' : '修改菜单' }}</h3>
          <button class="icon-close" type="button" @click="closeDialog">×</button>
        </header>

        <form class="modal-form" @submit.prevent="onSubmitDialog">
          <label v-if="dialogMode === 'edit'"><span>菜单ID</span><input :value="dialogForm.id" disabled /></label>
          <label>
            <span>所属系统 <em class="required-mark">*</em></span>
            <select v-model.number="dialogForm.systemId" required>
              <option v-for="s in systems" :key="s.id" :value="s.id">{{ s.systemName }}({{ s.systemCode }})</option>
            </select>
          </label>
          <label>
            <span>父级菜单 <em class="required-mark">*</em></span>
            <select v-model.number="dialogForm.parentId" required>
              <option :value="0">顶级菜单（无父级）</option>
              <option v-for="p in parentMenuOptions" :key="p.id" :value="p.id">
                {{ p.name }}（ID: {{ p.id }} / {{ p.path }}）
              </option>
            </select>
          </label>
          <label><span>路由路径 <em class="required-mark">*</em></span><input v-model.trim="dialogForm.path" required /></label>
          <label><span>菜单名称 <em class="required-mark">*</em></span><input v-model.trim="dialogForm.name" required /></label>
          <label><span>组件名 <em class="required-mark">*</em></span><input v-model.trim="dialogForm.component" required /></label>
          <label><span>排序编号 <em class="required-mark">*</em></span><input v-model.number="dialogForm.sortNo" required /></label>
          <label>
            <span>菜单状态 <em class="required-mark">*</em></span>
            <select v-model.number="dialogForm.visible">
              <option :value="1">显示</option>
              <option :value="0">隐藏</option>
            </select>
          </label>

          <div class="modal-actions">
            <button class="btn btn-primary" :disabled="loading">保存</button>
            <button class="btn btn-ghost" type="button" @click="closeDialog">取消</button>
          </div>
        </form>
      </article>
    </section>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import * as XLSX from 'xlsx'
import {
  createMenu,
  deleteMenu,
  getApiErrorMessage,
  listMenusPage,
  listSystemsPage,
  updateMenu,
  type MenuForm,
  type MenuItem,
  type SystemItem
} from '../api/admin'

type DialogForm = MenuForm & { id?: number }
type MenuImportRow = {
  systemId?: number | string
  parentId?: number | string
  path?: string
  name?: string
  component?: string
  sortNo?: number | string
  visible?: number | string
}

const menus = ref<MenuItem[]>([])
const allMenusForDialog = ref<MenuItem[]>([])
const systems = ref<SystemItem[]>([])
const loading = ref(false)
const message = ref('')
const messageType = ref<'success' | 'error'>('success')
const selectedMenuIds = ref<number[]>([])
const total = ref(0)
const fileInputRef = ref<HTMLInputElement | null>(null)
let debounceTimer: number | undefined

const query = ref({
  systemId: undefined as number | undefined,
  menuName: '',
  visibleStr: 'all' as 'all' | '1' | '0',
  page: 1,
  size: 10,
  sortBy: 'sortNo' as 'id' | 'name' | 'path' | 'sortNo' | 'visible',
  sortDir: 'asc' as 'asc' | 'desc'
})

const dialogVisible = ref(false)
const dialogMode = ref<'create' | 'edit'>('create')
const dialogForm = ref<DialogForm>({ systemId: 1, parentId: 0, path: '', name: '', component: '', sortNo: 1, visible: 1 })

const allChecked = computed(() => menus.value.length > 0 && menus.value.every((m) => selectedMenuIds.value.includes(m.id)))
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / query.value.size)))

const parentMenuOptions = computed(() => {
  const currentSystemId = dialogForm.value.systemId
  if (!currentSystemId) return []
  const currentEditingId = dialogMode.value === 'edit' ? dialogForm.value.id : undefined
  return allMenusForDialog.value
    .filter((m) => m.systemId === currentSystemId && m.id !== currentEditingId)
    .sort((a, b) => a.sortNo - b.sortNo || a.id - b.id)
})

const loadSystems = async () => {
  const res = await listSystemsPage({ page: 1, size: 1000, sortBy: 'id', sortDir: 'asc' })
  systems.value = res.data.data.items

  if (!query.value.systemId && systems.value.length > 0) {
    query.value.systemId = systems.value[0].id
  }
  if ((!dialogForm.value.systemId || !systems.value.some((s) => s.id === dialogForm.value.systemId)) && systems.value.length > 0) {
    dialogForm.value.systemId = systems.value[0].id
  }
}

const toggleRowSelection = (id: number, checked: boolean) => {
  if (checked) {
    if (!selectedMenuIds.value.includes(id)) selectedMenuIds.value.push(id)
  } else {
    selectedMenuIds.value = selectedMenuIds.value.filter((x) => x !== id)
  }
}

const toggleAll = (checked: boolean) => {
  selectedMenuIds.value = checked ? menus.value.map((m) => m.id) : []
}

const loadData = async () => {
  loading.value = true
  try {
    const [pageRes, allRes] = await Promise.all([
      listMenusPage({
        systemId: query.value.systemId,
        menuName: query.value.menuName || undefined,
        visible: query.value.visibleStr === 'all' ? undefined : Number(query.value.visibleStr),
        page: query.value.page,
        size: query.value.size,
        sortBy: query.value.sortBy,
        sortDir: query.value.sortDir
      }),
      listMenusPage({
        page: 1,
        size: 2000,
        sortBy: 'sortNo',
        sortDir: 'asc'
      })
    ])

    menus.value = pageRes.data.data.items
    total.value = pageRes.data.data.total
    allMenusForDialog.value = allRes.data.data.items
    selectedMenuIds.value = selectedMenuIds.value.filter((id) => menus.value.some((m) => m.id === id))
  } catch (error) {
    message.value = getApiErrorMessage(error, '加载菜单失败')
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  if (systems.value.length === 0) {
    notifyError('暂无可用系统，请先新增系统')
    return
  }
  dialogMode.value = 'create'
  dialogForm.value = {
    systemId: query.value.systemId || systems.value[0]?.id || 1,
    parentId: 0,
    path: '',
    name: '',
    component: '',
    sortNo: 1,
    visible: 1
  }
  dialogVisible.value = true
}

const openEdit = (item: MenuItem) => {
  dialogMode.value = 'edit'
  dialogForm.value = {
    id: item.id,
    systemId: item.systemId,
    parentId: item.parentId,
    path: item.path,
    name: item.name,
    component: item.component,
    sortNo: item.sortNo,
    visible: item.visible
  }
  selectedMenuIds.value = [item.id]
  dialogVisible.value = true
}

const openEditBySelected = () => {
  if (selectedMenuIds.value.length !== 1) {
    message.value = '请且仅选择一条菜单后再编辑'
    return
  }
  const selected = menus.value.find((m) => m.id === selectedMenuIds.value[0])
  if (!selected) {
    message.value = '未找到选中的菜单，请刷新后重试'
    return
  }
  openEdit(selected)
}

const closeDialog = () => {
  dialogVisible.value = false
}

const onSubmitDialog = async () => {
  const normalizedPath = dialogForm.value.path.trim()
  const normalizedName = dialogForm.value.name.trim()
  const normalizedComponent = dialogForm.value.component.trim()

  if (!dialogForm.value.systemId) {
    notifyError('请先选择所属系统')
    return
  }
  if (!normalizedPath || !normalizedName || !normalizedComponent) {
    notifyError('菜单路径、名称、组件不能为空')
    return
  }

  const duplicateMenu = allMenusForDialog.value.find((m) => {
    if (m.systemId !== dialogForm.value.systemId) return false
    if (dialogMode.value === 'edit' && m.id === dialogForm.value.id) return false
    return m.path.trim() === normalizedPath || m.name.trim() === normalizedName
  })

  if (duplicateMenu) {
    notifyError('菜单重复，请检查同系统下菜单路径或名称')
    return
  }

  const actionText = dialogMode.value === 'create' ? '新增' : '更新'
  if (!confirmAction(`确认提交并${actionText}该菜单吗？`)) {
    return
  }

  loading.value = true
  message.value = ''
  try {
    if (dialogMode.value === 'create') {
      const payload: MenuForm = {
        systemId: dialogForm.value.systemId,
        parentId: dialogForm.value.parentId,
        path: normalizedPath,
        name: normalizedName,
        component: normalizedComponent,
        sortNo: dialogForm.value.sortNo,
        visible: dialogForm.value.visible
      }
      await createMenu(payload)
      message.value = '菜单新增成功'
    } else {
      if (!dialogForm.value.id) return
      const { id, ...payload } = dialogForm.value
      await updateMenu(id, {
        ...payload,
        path: normalizedPath,
        name: normalizedName,
        component: normalizedComponent
      })
      message.value = '菜单更新成功'
    }

    dialogVisible.value = false
    await loadData()
  } catch (error) {
    message.value = getApiErrorMessage(error, dialogMode.value === 'create' ? '新增菜单失败' : '更新菜单失败')
  } finally {
    loading.value = false
  }
}

const removeMenu = async (id: number) => {
  loading.value = true
  message.value = ''
  try {
    await deleteMenu(id)
    selectedMenuIds.value = selectedMenuIds.value.filter((x) => x !== id)
    message.value = `已删除菜单 ID ${id}`
    await loadData()
  } catch (error) {
    message.value = getApiErrorMessage(error, `删除菜单 ID ${id} 失败`)
  } finally {
    loading.value = false
  }
}

const removeSelected = async () => {
  if (selectedMenuIds.value.length === 0) return
  if (!confirmAction(`确认删除选中的 ${selectedMenuIds.value.length} 条菜单吗？`)) return
  loading.value = true
  message.value = ''
  try {
    await Promise.all(selectedMenuIds.value.map((id) => deleteMenu(id)))
    selectedMenuIds.value = []
    await loadData()
    message.value = '批量删除成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '批量删除失败')
  } finally {
    loading.value = false
  }
}

const goPage = (target: number) => {
  if (target < 1 || target > totalPages.value) return
  query.value.page = target
  loadData()
}

const toggleSort = (field: 'id' | 'name' | 'path' | 'sortNo' | 'visible') => {
  if (query.value.sortBy === field) {
    query.value.sortDir = query.value.sortDir === 'asc' ? 'desc' : 'asc'
  } else {
    query.value.sortBy = field
    query.value.sortDir = 'asc'
  }
  query.value.page = 1
  loadData()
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
    const buffer = await file.arrayBuffer()
    const wb = XLSX.read(buffer, { type: 'array' })
    const ws = wb.Sheets[wb.SheetNames[0]]
    const rows = XLSX.utils.sheet_to_json<MenuImportRow>(ws, { defval: '' })

    if (rows.length === 0) {
      message.value = '导入文件没有可用数据'
      return
    }

    const allRes = await listMenusPage({ page: 1, size: 1000 })
    const existingByPath = new Map(allRes.data.data.items.map((m) => [m.path, m]))

    let created = 0
    let updated = 0
    let skipped = 0

    for (const row of rows) {
      if (!row.path || !row.name || !row.component) {
        skipped += 1
        continue
      }
      const payload: MenuForm = {
        systemId: Number(row.systemId ?? (query.value.systemId || systems.value[0]?.id || 1)),
        parentId: Number(row.parentId ?? 0),
        path: String(row.path).trim(),
        name: String(row.name).trim(),
        component: String(row.component).trim(),
        sortNo: Number(row.sortNo ?? 1),
        visible: Number(row.visible ?? 1) === 0 ? 0 : 1
      }

      const existing = existingByPath.get(payload.path)
      if (existing) {
        await updateMenu(existing.id, payload)
        updated += 1
      } else {
        await createMenu(payload)
        created += 1
      }
    }

    await loadData()
    message.value = `导入完成：新增 ${created}，更新 ${updated}，跳过 ${skipped}`
  } catch (error) {
    message.value = getApiErrorMessage(error, '导入失败，请检查列名 systemId/parentId/path/name/component/sortNo/visible')
  } finally {
    loading.value = false
    input.value = ''
  }
}

const exportMenus = () => {
  const rows = menus.value.map((m) => ({
    id: m.id,
    systemId: m.systemId,
    systemCode: m.systemCode,
    systemName: m.systemName,
    parentId: m.parentId,
    path: m.path,
    name: m.name,
    component: m.component,
    sortNo: m.sortNo,
    visible: m.visible
  }))
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'menus')
  XLSX.writeFile(wb, `menus-${Date.now()}.xlsx`)
  notifySuccess('菜单已导出为 Excel')
}

const downloadImportTemplate = () => {
  const rows = [{ systemId: systems.value[0]?.id || 1, parentId: 0, path: '/system/example', name: '示例菜单', component: 'ExampleView', sortNo: 1, visible: 1 }]
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'menu-import-template')
  XLSX.writeFile(wb, 'menu-import-template.xlsx')
  notifySuccess('模板下载成功')
}

let tipTimer: number | undefined
const flashMessage = (text: string, type: 'success' | 'error' = 'success') => {
  messageType.value = type
  message.value = text
  window.clearTimeout(tipTimer)
  tipTimer = window.setTimeout(() => {
    message.value = ''
  }, 3000)
}

const notifySuccess = (text: string) => flashMessage(text, 'success')

const notifyError = (text: string) => {
  window.alert(text)
  flashMessage(text, 'error')
}

const confirmAction = (text: string) => window.confirm(text)

watch(
  () => [query.value.systemId, query.value.menuName, query.value.visibleStr, query.value.size],
  () => {
    query.value.page = 1
    window.clearTimeout(debounceTimer)
    debounceTimer = window.setTimeout(() => {
      loadData()
    }, 300)
  }
)

onMounted(async () => {
  try {
    await loadSystems()
  } catch (error) {
    message.value = getApiErrorMessage(error, '加载系统列表失败')
  }
  await loadData()
})
</script>

<style scoped>
.menu-page { padding: 16px; display: grid; gap: 14px; background: #f5f7fb; }
.page-header { display: flex; justify-content: space-between; align-items: center; background: #fff; border: 1px solid #e7ecf3; border-radius: 8px; padding: 14px 16px; gap: 12px; }
.header-actions { display: flex; gap: 8px; flex-wrap: wrap; }
.hidden-input { display: none; }
.page-header h2 { margin: 0; font-size: 28px; }
.page-header p { margin: 6px 0 0; color: #6b7280; font-size: 13px; }
.toolbar { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
.batch-bar { display: flex; align-items: center; gap: 8px; color: #6b7280; font-size: 13px; }
.msg { margin: 0; color: #0f766e; font-size: 13px; }
.table-wrap { overflow: auto; background: #fff; border: 1px solid #e7ecf3; border-radius: 8px; }
table { width: 100%; border-collapse: collapse; }
th, td { border: 1px solid #e7ecf3; padding: 10px; font-size: 13px; text-align: left; white-space: nowrap; }
th { background: #f8fafc; cursor: pointer; }
th:hover { background: #eff6ff; }
.selected { background: #eff6ff; }
.ui-check { width: 16px; height: 16px; accent-color: #3b82f6; cursor: pointer; }
.ops { display: flex; gap: 8px; }
.empty { text-align: center; color: #6b7280; }
.pager { display: flex; align-items: center; justify-content: flex-end; gap: 12px; color: #6b7280; }
.tag { display: inline-flex; align-items: center; justify-content: center; min-width: 52px; height: 24px; border-radius: 12px; font-size: 12px; }
.tag-enable { background: #dcfce7; color: #166534; }
.tag-disable { background: #fee2e2; color: #991b1b; }
.btn { border: none; border-radius: 6px; height: 36px; padding: 0 14px; cursor: pointer; font-size: 13px; }
.btn-primary { background: #2563eb; color: #fff; }
.btn-ghost { border: 1px solid #dbe3ef; background: #fff; color: #374151; }
.btn-small { height: 30px; padding: 0 10px; }
.btn-edit { background: #3b82f6; color: #fff; }
.btn-danger { background: #ef4444; color: #fff; }
.btn:disabled { opacity: .6; cursor: not-allowed; }
.modal-mask { position: fixed; inset: 0; background: rgba(0,0,0,.45); display: grid; place-items: center; z-index: 1000; }
.modal-card { width: min(680px, calc(100vw - 24px)); background: #fff; border-radius: 10px; box-shadow: 0 18px 44px rgba(15,23,42,.22); }
.modal-header { display: flex; align-items: center; justify-content: space-between; padding: 14px 16px; border-bottom: 1px solid #e7ecf3; }
.modal-header h3 { margin: 0; font-size: 17px; font-weight: 600; color: #111827; }
.icon-close { border: none; background: transparent; font-size: 20px; cursor: pointer; color: #6b7280; }
.modal-form { padding: 16px; display: grid; gap: 12px; }
.modal-form label { display: grid; gap: 6px; }
.modal-form span { font-size: 12px; color: #6b7280; }
.required-mark { color: #dc2626; font-style: normal; margin-left: 2px; font-weight: 600; }
input, select { border: 1px solid #dbe3ef; border-radius: 6px; height: 36px; padding: 0 10px; font-size: 13px; outline: none; background: #fff; }
input:focus, select:focus { border-color: #3b82f6; box-shadow: 0 0 0 2px rgba(59,130,246,.16); }
.modal-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 8px; }
@media (max-width: 980px) { .toolbar { grid-template-columns: 1fr; } }
</style>
