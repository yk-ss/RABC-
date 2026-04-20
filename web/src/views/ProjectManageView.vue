<template>
  <section class="proj-page">
    <header class="page-header">
      <div>
        <h2>项目管理</h2>
        <p>维护项目编码、归属系统、负责人与状态。</p>
      </div>
      <div class="header-actions">
        <button class="btn btn-ghost" :disabled="loading" @click="loadData">刷新数据</button>
        <button class="btn btn-ghost" :disabled="loading" @click="triggerImport">批量导入</button>
        <button class="btn btn-ghost" :disabled="loading" @click="downloadImportTemplate">下载模板</button>
        <button class="btn btn-ghost" :disabled="loading || projects.length === 0" @click="exportProjects">批量导出</button>
        <button class="btn btn-primary" :disabled="loading" @click="openCreateModal">新增项目</button>
        <input ref="fileInputRef" type="file" accept=".xlsx,.xls,.csv" class="hidden-input" @change="onFileSelected" />
      </div>
    </header>

    <p v-if="message" :class="['msg', messageType === 'success' ? 'msg-success' : 'msg-error']">{{ message }}</p>

    <div class="batch-bar">
      <button class="btn btn-ghost" :disabled="selectedProjectIds.length === 0 || loading" @click="batchSetStatus(1)">批量启用</button>
      <button class="btn btn-ghost" :disabled="selectedProjectIds.length === 0 || loading" @click="batchSetStatus(0)">批量禁用</button>
      <button class="btn btn-danger" :disabled="selectedProjectIds.length === 0 || loading" @click="batchDelete">批量删除</button>
      <span>已选 {{ selectedProjectIds.length }} 项</span>
    </div>

    <div class="table-wrap">
      <table>
        <thead><tr><th style="width:44px;"><input type="checkbox" class="ui-check" :checked="allChecked" @change="toggleAll(($event.target as HTMLInputElement).checked)" /></th><th>ID</th><th>系统</th><th>项目编码</th><th>项目名称</th><th>负责人</th><th>状态</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-for="p in projects" :key="p.id" :class="{ selected: selectedProjectIds.includes(p.id) }">
            <td><input type="checkbox" class="ui-check" :checked="selectedProjectIds.includes(p.id)" @change="toggleOne(p.id, ($event.target as HTMLInputElement).checked)" /></td>
            <td>{{ p.id }}</td>
            <td>{{ p.systemName }}({{ p.systemCode }})</td>
            <td>{{ p.projectCode }}</td>
            <td>{{ p.projectName }}</td>
            <td>{{ p.ownerUserId || '-' }}</td>
            <td>
              <span :class="['tag', p.status === 1 ? 'tag-enable' : 'tag-disable']">{{ p.status === 1 ? '启用' : '禁用' }}</span>
            </td>
            <td class="ops">
              <button class="btn btn-small btn-edit" @click="startEdit(p)">编辑</button>
              <button class="btn btn-small btn-danger" @click="openDeleteModal(p)">删除</button>
            </td>
          </tr>
          <tr v-if="projects.length === 0"><td colspan="8" class="empty">暂无项目数据</td></tr>
        </tbody>
      </table>
    </div>

    <section v-if="showCreateModal" class="modal-mask" @click.self="showCreateModal = false">
      <article class="modal-card">
        <header class="modal-header">
          <h3>新增项目</h3>
          <button class="icon-close" type="button" @click="showCreateModal = false">×</button>
        </header>
        <form class="modal-form" @submit.prevent="onCreate">
          <label>
            <span>所属系统</span>
            <select v-model.number="createForm.systemId" required>
              <option v-for="s in systems" :key="s.id" :value="s.id">{{ s.systemName }} ({{ s.systemCode }})</option>
            </select>
          </label>
          <label><span>项目编码</span><input v-model.trim="createForm.projectCode" required /></label>
          <label><span>项目名称</span><input v-model.trim="createForm.projectName" required /></label>
          <label><span>负责人用户ID（可空）</span><input v-model.number="createForm.ownerUserId" /></label>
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
          <h3>编辑项目 #{{ editForm.id }}</h3>
          <button class="icon-close" type="button" @click="editForm = null">×</button>
        </header>
        <form class="modal-form" @submit.prevent="onUpdate">
          <label>
            <span>所属系统</span>
            <select v-model.number="editForm.systemId" required>
              <option v-for="s in systems" :key="s.id" :value="s.id">{{ s.systemName }} ({{ s.systemCode }})</option>
            </select>
          </label>
          <label><span>项目编码</span><input v-model.trim="editForm.projectCode" required /></label>
          <label><span>项目名称</span><input v-model.trim="editForm.projectName" required /></label>
          <label><span>负责人用户ID（可空）</span><input v-model.number="editForm.ownerUserId" /></label>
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
        <h3>删除项目</h3>
        <p>确认删除项目“{{ deleteTarget.projectName }}”吗？该操作不可恢复。</p>
        <div class="modal-actions">
          <button class="btn btn-danger" :disabled="loading" @click="removeProjectConfirmed">确认删除</button>
          <button class="btn btn-ghost" type="button" @click="deleteTarget = null">取消</button>
        </div>
      </article>
    </section>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import * as XLSX from 'xlsx'
import { createProject, deleteProject, getApiErrorMessage, listProjectsPage, listSystemsPage, updateProject, type ProjectForm, type ProjectItem, type SystemItem } from '../api/admin'

type ProjectImportRow = {
  systemId?: number | string
  projectCode?: string
  projectName?: string
  ownerUserId?: number | string
  status?: number | string
}

const projects = ref<ProjectItem[]>([])
const systems = ref<SystemItem[]>([])
const loading = ref(false)
const message = ref('')
const messageType = ref<'success' | 'error'>('success')

const showCreateModal = ref(false)
const createForm = ref<ProjectForm>({ systemId: 1, projectCode: '', projectName: '', ownerUserId: null, status: 1 })
const editForm = ref<(ProjectForm & { id: number }) | null>(null)
const deleteTarget = ref<null | { id: number; projectName: string }>(null)
const selectedProjectIds = ref<number[]>([])
const allChecked = computed(() => projects.value.length > 0 && projects.value.every((p) => selectedProjectIds.value.includes(p.id)))

const loadData = async () => {
  loading.value = true
  try {
    const [projectRes, systemRes] = await Promise.all([
      listProjectsPage({ page: 1, size: 100, sortBy: 'id', sortDir: 'asc' }),
      listSystemsPage({ page: 1, size: 200, sortBy: 'id', sortDir: 'asc' })
    ])
    projects.value = projectRes.data.data.items
    systems.value = systemRes.data.data.items
    selectedProjectIds.value = selectedProjectIds.value.filter((id) => projects.value.some((p) => p.id === id))
  } catch (error) {
    message.value = getApiErrorMessage(error, '加载项目失败')
  } finally {
    loading.value = false
  }
}

const openCreateModal = () => {
  createForm.value = { systemId: systems.value[0]?.id || 1, projectCode: '', projectName: '', ownerUserId: null, status: 1 }
  showCreateModal.value = true
}

const onCreate = async () => {
  loading.value = true
  message.value = ''
  try {
    await createProject(createForm.value)
    showCreateModal.value = false
    await loadData()
    message.value = '项目新增成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '新增项目失败')
  } finally {
    loading.value = false
  }
}

const startEdit = (item: ProjectItem) => {
  editForm.value = {
    id: item.id,
    systemId: item.systemId,
    projectCode: item.projectCode,
    projectName: item.projectName,
    ownerUserId: item.ownerUserId,
    status: item.status
  }
}

const onUpdate = async () => {
  if (!editForm.value) return
  loading.value = true
  message.value = ''
  try {
    const { id, ...payload } = editForm.value
    await updateProject(id, payload)
    editForm.value = null
    await loadData()
    message.value = '项目更新成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '更新项目失败')
  } finally {
    loading.value = false
  }
}

const toggleOne = (id: number, checked: boolean) => {
  if (checked) {
    if (!selectedProjectIds.value.includes(id)) selectedProjectIds.value.push(id)
  } else {
    selectedProjectIds.value = selectedProjectIds.value.filter((x) => x !== id)
  }
}

const toggleAll = (checked: boolean) => {
  selectedProjectIds.value = checked ? projects.value.map((p) => p.id) : []
}

const batchSetStatus = async (status: 0 | 1) => {
  if (selectedProjectIds.value.length === 0) return
  loading.value = true
  message.value = ''
  try {
    const targets = projects.value.filter((p) => selectedProjectIds.value.includes(p.id))
    await Promise.all(targets.map((p) => updateProject(p.id, {
      systemId: p.systemId,
      projectCode: p.projectCode,
      projectName: p.projectName,
      ownerUserId: p.ownerUserId,
      status
    })))
    await loadData()
    message.value = status === 1 ? '批量启用成功' : '批量禁用成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '批量更新状态失败')
  } finally {
    loading.value = false
  }
}

const batchDelete = async () => {
  if (selectedProjectIds.value.length === 0) return
  if (!window.confirm(`确认删除已选中的 ${selectedProjectIds.value.length} 个项目吗？`)) return
  loading.value = true
  message.value = ''
  try {
    await Promise.all(selectedProjectIds.value.map((id) => deleteProject(id)))
    selectedProjectIds.value = []
    await loadData()
    message.value = '批量删除成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '批量删除失败')
  } finally {
    loading.value = false
  }
}

const openDeleteModal = (item: ProjectItem) => {
  deleteTarget.value = { id: item.id, projectName: item.projectName }
}

const removeProjectConfirmed = async () => {
  if (!deleteTarget.value) return
  loading.value = true
  message.value = ''
  try {
    await deleteProject(deleteTarget.value.id)
    selectedProjectIds.value = selectedProjectIds.value.filter((id) => id !== deleteTarget.value!.id)
    deleteTarget.value = null
    await loadData()
    message.value = '删除成功'
  } catch (error) {
    message.value = getApiErrorMessage(error, '删除项目失败')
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
    const rows = XLSX.utils.sheet_to_json<ProjectImportRow>(ws, { defval: '' })

    if (rows.length === 0) {
      message.value = '导入文件没有可用数据'
      return
    }

    let created = 0
    let skipped = 0

    for (const row of rows) {
      if (!row.projectCode || !row.projectName) {
        skipped += 1
        continue
      }
      await createProject({
        systemId: Number(row.systemId ?? 1),
        projectCode: String(row.projectCode).trim(),
        projectName: String(row.projectName).trim(),
        ownerUserId: row.ownerUserId ? Number(row.ownerUserId) : null,
        status: Number(row.status ?? 1) === 0 ? 0 : 1
      })
      created += 1
    }

    await loadData()
    message.value = `导入完成：新增 ${created}，跳过 ${skipped}`
  } catch (error) {
    message.value = getApiErrorMessage(error, '导入失败，请检查列名 systemId/projectCode/projectName/ownerUserId/status')
  } finally {
    loading.value = false
    if (input) input.value = ''
  }
}

const exportProjects = () => {
  const rows = projects.value.map((p) => ({
    id: p.id,
    systemId: p.systemId,
    systemCode: p.systemCode,
    systemName: p.systemName,
    projectCode: p.projectCode,
    projectName: p.projectName,
    ownerUserId: p.ownerUserId,
    status: p.status
  }))
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'projects')
  XLSX.writeFile(wb, `projects-${Date.now()}.xlsx`)
  flashMessage('项目已导出为 Excel')
}

const downloadImportTemplate = () => {
  const rows = [{ systemId: 1, projectCode: 'DEMO-PROJECT', projectName: '示例项目', ownerUserId: 1, status: 1 }]
  const ws = XLSX.utils.json_to_sheet(rows)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'project-import-template')
  XLSX.writeFile(wb, 'project-import-template.xlsx')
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
.proj-page { padding: 16px; display: grid; gap: 14px; background: #f5f7fb; }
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
