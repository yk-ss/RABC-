<template>
  <section class="sys-page">
    <header class="page-header">
      <div>
        <h2>系统管理</h2>
        <p>维护系统编码、名称与状态信息。</p>
      </div>
      <div class="header-actions">
        <button class="btn btn-ghost" :disabled="loading" @click="loadData">刷新数据</button>
        <button class="btn btn-ghost" :disabled="loading" @click="triggerImport">批量导入</button>
        <button class="btn btn-ghost" :disabled="loading" @click="downloadImportTemplate">下载模板</button>
        <button class="btn btn-ghost" :disabled="loading || systems.length === 0" @click="exportSystems">批量导出</button>
        <button class="btn btn-primary" :disabled="loading" @click="openCreateModal">新增系统</button>
        <input ref="fileInputRef" type="file" accept=".xlsx,.xls,.csv" class="hidden-input" @change="onFileSelected" />
      </div>
    </header>

    <p v-if="message" :class="['msg', messageType === 'success' ? 'msg-success' : 'msg-error']">{{ message }}</p>

    <div class="batch-bar">
      <button class="btn btn-ghost" :disabled="selectedSystemIds.length === 0 || loading" @click="batchSetStatus(1)">批量启用</button>
      <button class="btn btn-ghost" :disabled="selectedSystemIds.length === 0 || loading" @click="batchSetStatus(0)">批量禁用</button>
      <button class="btn btn-danger" :disabled="selectedSystemIds.length === 0 || loading" @click="batchDelete">批量删除</button>
      <span>已选 {{ selectedSystemIds.length }} 项</span>
    </div>

    <div class="table-wrap">
      <table>
        <thead><tr><th style="width:44px;"><input type="checkbox" class="ui-check" :checked="allChecked" @change="toggleAll(($event.target as HTMLInputElement).checked)" /></th><th>ID</th><th>编码</th><th>名称</th><th>状态</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="s in systems" :key="s.id" :class="{ selected: selectedSystemIds.includes(s.id) }">
            <td><input type="checkbox" class="ui-check" :checked="selectedSystemIds.includes(s.id)" @change="toggleOne(s.id, ($event.target as HTMLInputElement).checked)" /></td>
            <td>{{ s.id }}</td>
            <td>{{ s.systemCode }}</td>
            <td>{{ s.systemName }}</td>
            <td>
              <span :class="['tag', s.status === 1 ? 'tag-enable' : 'tag-disable']">{{ s.status === 1 ? '启用' : '禁用' }}</span>
            </td>
            <td class="ops">
              <button class="btn btn-small btn-edit" @click="startEdit(s)">编辑</button>
              <button class="btn btn-small btn-danger" @click="openDeleteModal(s)">删除</button>
            </td>
          </tr>
          <tr v-if="systems.length === 0"><td colspan="6" class="empty">暂无系统数据</td></tr>
        </tbody>
      </table>
    </div>

    <section v-if="showCreateModal" class="modal-mask" @click.self="showCreateModal = false">
      <article class="modal-card">
        <header class="modal-header">
          <h3>新增系统</h3>
          <button class="icon-close" type="button" @click="showCreateModal = false">×</button>
        </header>
        <form class="modal-form" @submit.prevent="onCreate">
          <label><span>系统编码</span><input v-model.trim="createForm.systemCode" required /></label>
          <label><span>系统名称</span><input v-model.trim="createForm.systemName" required /></label>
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
          <h3>编辑系统 #{{ editForm.id }}</h3>
          <button class="icon-close" type="button" @click="editForm = null">×</button>
        </header>
        <form class="modal-form" @submit.prevent="onUpdate">
          <label><span>系统编码</span><input v-model.trim="editForm.systemCode" required /></label>
          <label><span>系统名称</span><input v-model.trim="editForm.systemName" required /></label>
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
        <h3>删除系统</h3>
        <p>确认删除系统“{{ deleteTarget.systemName }}”吗？该操作不可恢复。</p>
        <div class="modal-actions">
          <button class="btn btn-danger" :disabled="loading" @click="removeSystemConfirmed">确认删除</button>
          <button class="btn btn-ghost" type="button" @click="deleteTarget = null">取消</button>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import * as XLSX from 'xlsx'
import { createSystem, deleteSystem, getApiErrorMessage, listSystemsPage, updateSystem, type SystemForm, type SystemItem } from '../api/admin'

const systems = ref<SystemItem[]>([])
const loading = ref(false)
const message = ref('')
const messageType = ref<'success' | 'error'>('success')

type SystemImportRow = {
  systemCode?: string
  systemName?: string
  status?: number | string
}

const fileInputRef = ref<HTMLInputElement | null>(null)

const showCreateModal = ref(false)
const createForm = ref<SystemForm>({ systemCode: '', systemName: '', status: 1 })
const editForm = ref<(SystemForm & { id: number }) | null>(null)
const deleteTarget = ref<null | { id: number; systemName: string }>(null)
const selectedSystemIds = ref<number[]>([])
const allChecked = computed(() => systems.value.length > 0 && systems.value.every((s) => selectedSystemIds.value.includes(s.id)))

const loadData = async () => {
  loading.value = true
  try {
    const res = await listSystemsPage({ page: 1, size: 100, sortBy: 'id', sortDir: 'asc' })
    systems.value = res.data.data.items
    selectedSystemIds.value = selectedSystemIds.value.filter((id) => systems.value.some((s) => s.id === id))
  } catch (error) {
    message.value = getApiErrorMessage(error, '加载系统列表失败')
  } finally {
    loading.value = false
  }
}

const openCreateModal = () => {
  createForm.value = { systemCode: '', systemName: '', status: 1 }
  showCreateModal.value = true
}

const onCreate = async () => {
  loading.value = true
  message.value = ''
  try {
    await createSystem(createForm.value)
    showCreateModal.value = false
    await loadData()
    message.value = '系统新增成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '新增系统失败')
  } finally {
    loading.value = false
  }
}

const startEdit = (s: SystemItem) => {
  editForm.value = { id: s.id, systemCode: s.systemCode, systemName: s.systemName, status: s.status }
}

const onUpdate = async () => {
  if (!editForm.value) return
  loading.value = true
  message.value = ''
  try {
    const { id, ...payload } = editForm.value
    await updateSystem(id, payload)
    editForm.value = null
    await loadData()
    message.value = '系统更新成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '更新系统失败')
  } finally {
    loading.value = false
  }
}

const toggleOne = (id: number, checked: boolean) => {
  if (checked) {
    if (!selectedSystemIds.value.includes(id)) selectedSystemIds.value.push(id)
  } else {
    selectedSystemIds.value = selectedSystemIds.value.filter((x) => x !== id)
  }
}

const toggleAll = (checked: boolean) => {
  selectedSystemIds.value = checked ? systems.value.map((s) => s.id) : []
}

const batchSetStatus = async (status: 0 | 1) => {
  if (selectedSystemIds.value.length === 0) return
  loading.value = true
  message.value = ''
  try {
    const targets = systems.value.filter((s) => selectedSystemIds.value.includes(s.id))
    await Promise.all(targets.map((s) => updateSystem(s.id, { systemCode: s.systemCode, systemName: s.systemName, status })))
    await loadData()
    message.value = status === 1 ? '批量启用成功' : '批量禁用成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '批量更新状态失败')
  } finally {
    loading.value = false
  }
}

const batchDelete = async () => {
  if (selectedSystemIds.value.length === 0) return
  if (!window.confirm(`确认删除已选中的 ${selectedSystemIds.value.length} 个系统吗？`)) return
  loading.value = true
  message.value = ''
  try {
    await Promise.all(selectedSystemIds.value.map((id) => deleteSystem(id)))
    selectedSystemIds.value = []
    await loadData()
    message.value = '批量删除成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '批量删除失败')
  } finally {
    loading.value = false
  }
}

const openDeleteModal = (s: SystemItem) => {
  deleteTarget.value = { id: s.id, systemName: s.systemName }
}

const removeSystemConfirmed = async () => {
  if (!deleteTarget.value) return
  loading.value = true
  message.value = ''
  try {
    await deleteSystem(deleteTarget.value.id)
    selectedSystemIds.value = selectedSystemIds.value.filter((id) => id !== deleteTarget.value!.id)
    deleteTarget.value = null
    await loadData()
    flashMessage('删除成功')
  } catch (error) {
    message.value = getApiErrorMessage(error, '删除系统失败')
  } finally {
    loading.value = false
  }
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
    const rows = XLSX.utils.sheet_to_json<SystemImportRow>(ws, { defval: '' })

    if (rows.length === 0) {
      flashMessage('导入文件没有可用数据')
      return
    }

    const allRes = await listSystemsPage({ page: 1, size: 1000 })
    const existingByCode = new Map(allRes.data.data.items.map((s) => [s.systemCode, s]))

    let created = 0
    let updated = 0
    let skipped = 0

    for (const row of rows) {
      if (!row.systemCode || !row.systemName) {
        skipped += 1
        continue
      }
      const payload = {
        systemCode: String(row.systemCode).trim(),
        systemName: String(row.systemName).trim(),
        status: Number(row.status ?? 1) === 0 ? 0 : 1
      }
      const existing = existingByCode.get(payload.systemCode)
      if (existing) {
        await updateSystem(existing.id, payload)
        updated += 1
      } else {
        await createSystem(payload)
        created += 1
      }
    }

    await loadData()
    flashMessage(`导入完成：新增 ${created}，更新 ${updated}，跳过 ${skipped}`)
  } catch (error) {
    message.value = getApiErrorMessage(error, '导入失败，请检查列名 systemCode/systemName/status')
  } finally {
    loading.value = false
    input.value = ''
  }
}

const exportSystems = () => {
  const rows = systems.value.map((s) => ({
    id: s.id,
    systemCode: s.systemCode,
    systemName: s.systemName,
    status: s.status
  }))
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'systems')
  XLSX.writeFile(wb, `systems-${Date.now()}.xlsx`)
  flashMessage('系统已导出为 Excel')
}

const downloadImportTemplate = () => {
  const rows = [{ systemCode: 'DEMO_SYS', systemName: '示例系统', status: 1 }]
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'system-import-template')
  XLSX.writeFile(wb, 'system-import-template.xlsx')
  flashMessage('模板下载成功')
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

onMounted(loadData)
</script>

<style scoped>
.sys-page { padding: 16px; display: grid; gap: 14px; background: #f5f7fb; }
.page-header { display: flex; justify-content: space-between; align-items: center; background: #fff; border-radius: 8px; border: 1px solid #e7ecf3; padding: 14px 16px; }
.page-header h2 { margin: 0; font-size: 28px; }
.page-header p { margin: 6px 0 0; color: #6b7280; font-size: 13px; }
.hidden-input { display: none; }
.import-tip { margin: 0; color: #64748b; font-size: 12px; }
.msg { margin: 0; color: #0f766e; font-size: 13px; }
.batch-bar { display: flex; align-items: center; gap: 8px; color: #6b7280; font-size: 13px; }
.table-wrap { overflow: auto; background: #fff; border: 1px solid #e7ecf3; border-radius: 8px; }
table { width: 100%; border-collapse: collapse; }
th, td { border: 1px solid #e7ecf3; padding: 10px; font-size: 13px; text-align: left; white-space: nowrap; }
th { background: #f8fafc; color: #111827; }
.selected { background: #eff6ff; }
.ui-check { width: 16px; height: 16px; accent-color: #3b82f6; cursor: pointer; }
.ops { display: flex; gap: 8px; }
.empty { text-align: center; color: #6b7280; }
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
input, select { border: 1px solid #dbe3ef; border-radius: 6px; height: 36px; padding: 0 10px; font-size: 13px; outline: none; background: #fff; }
input:focus, select:focus { border-color: #3b82f6; box-shadow: 0 0 0 2px rgba(59,130,246,.16); }
.modal-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 8px; }
.confirm-card { width: min(440px, calc(100vw - 24px)); background: #fff; border-radius: 10px; box-shadow: 0 18px 44px rgba(15,23,42,.22); padding: 20px; }
.confirm-card h3 { margin: 0 0 10px; font-size: 18px; color: #111827; }
.confirm-card p { margin: 0; color: #4b5563; line-height: 1.6; }
</style>
