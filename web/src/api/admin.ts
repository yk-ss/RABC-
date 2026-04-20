import http from './http'

export interface ApiEnvelope<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  size: number
}

export interface RoleItem {
  id: number
  roleCode: string
  roleName: string
  status: number
  systemId?: number
  systemCode?: string
  systemName?: string
}

export interface RoleForm {
  roleCode: string
  roleName: string
  status: number
  systemId?: number
  menuIds?: number[]
}

export interface UserItem {
  id: number
  username: string
  nickname: string
  status: number
  roleIds: number[]
  roleCode: string | null
  roleName: string | null
}

export interface UserForm {
  username: string
  password?: string
  nickname: string
  status: number
  roleIds?: number[]
}

export interface SystemItem {
  id: number
  systemCode: string
  systemName: string
  status: number
}

export interface SystemForm {
  systemCode: string
  systemName: string
  status: number
}

export interface MenuItem {
  id: number
  systemId: number
  systemCode: string
  systemName: string
  parentId: number
  path: string
  name: string
  component: string
  sortNo: number
  visible: number
}

export interface MenuForm {
  systemId: number
  parentId: number
  path: string
  name: string
  component: string
  sortNo: number
  visible: number
}

export interface UserPageQuery {
  username?: string
  nickname?: string
  status?: number
  page?: number
  size?: number
  sortBy?: 'id' | 'username' | 'nickname' | 'status'
  sortDir?: 'asc' | 'desc'
}

export interface RolePageQuery {
  roleCode?: string
  roleName?: string
  status?: number
  page?: number
  size?: number
  sortBy?: 'id' | 'roleCode' | 'roleName' | 'status'
  sortDir?: 'asc' | 'desc'
}

export interface SystemPageQuery {
  systemCode?: string
  systemName?: string
  status?: number
  page?: number
  size?: number
  sortBy?: 'id' | 'systemCode' | 'systemName' | 'status'
  sortDir?: 'asc' | 'desc'
}

export interface MenuPageQuery {
  systemId?: number
  menuName?: string
  visible?: number
  page?: number
  size?: number
  sortBy?: 'id' | 'name' | 'path' | 'sortNo' | 'visible'
  sortDir?: 'asc' | 'desc'
}

export interface ProjectItem {
  id: number
  systemId: number
  systemCode: string
  systemName: string
  projectCode: string
  projectName: string
  ownerUserId: number | null
  status: number
}

export interface ProjectForm {
  systemId: number
  projectCode: string
  projectName: string
  ownerUserId?: number | null
  status: number
}

export interface ProjectPageQuery {
  systemId?: number
  projectCode?: string
  projectName?: string
  status?: number
  page?: number
  size?: number
  sortBy?: 'id' | 'projectCode' | 'projectName' | 'status'
  sortDir?: 'asc' | 'desc'
}

export const listUsers = () => http.get<ApiEnvelope<UserItem[]>>('/api/admin/users')
export const listUsersPage = (params: UserPageQuery) =>
  http.get<ApiEnvelope<PageResult<UserItem>>>('/api/admin/users/page', { params })
export const createUser = (data: UserForm) => http.post<ApiEnvelope<UserItem>>('/api/admin/users', data)
export const updateUser = (id: number, data: UserForm) => http.put<ApiEnvelope<UserItem>>(`/api/admin/users/${id}`, data)
export const deleteUser = (id: number) => http.delete<ApiEnvelope<string>>(`/api/admin/users/${id}`)

export const listRoles = () => http.get<ApiEnvelope<RoleItem[]>>('/api/admin/roles')
export const listRolesPage = (params: RolePageQuery) =>
  http.get<ApiEnvelope<PageResult<RoleItem>>>('/api/admin/roles/page', { params })
export const createRole = (data: RoleForm) => http.post<ApiEnvelope<RoleItem>>('/api/admin/roles', data)
export const updateRole = (id: number, data: RoleForm) => http.put<ApiEnvelope<RoleItem>>(`/api/admin/roles/${id}`, data)
export const deleteRole = (id: number) => http.delete<ApiEnvelope<string>>(`/api/admin/roles/${id}`)
export const getRoleMenuIdsBySystem = (id: number, systemId: number) =>
  http.get<ApiEnvelope<number[]>>(`/api/admin/roles/${id}/menus`, { params: { systemId } })

export const listSystemsPage = (params: SystemPageQuery) =>
  http.get<ApiEnvelope<PageResult<SystemItem>>>('/api/admin/systems/page', { params })
export const createSystem = (data: SystemForm) => http.post<ApiEnvelope<SystemItem>>('/api/admin/systems', data)
export const updateSystem = (id: number, data: SystemForm) => http.put<ApiEnvelope<SystemItem>>(`/api/admin/systems/${id}`, data)
export const deleteSystem = (id: number) => http.delete<ApiEnvelope<string>>(`/api/admin/systems/${id}`)

export const listMenusPage = (params: MenuPageQuery) =>
  http.get<ApiEnvelope<PageResult<MenuItem>>>('/api/admin/menus/page', { params })
export const createMenu = (data: MenuForm) => http.post<ApiEnvelope<MenuItem>>('/api/admin/menus', data)
export const updateMenu = (id: number, data: MenuForm) => http.put<ApiEnvelope<MenuItem>>(`/api/admin/menus/${id}`, data)
export const deleteMenu = (id: number) => http.delete<ApiEnvelope<string>>(`/api/admin/menus/${id}`)

export const listProjectsPage = (params: ProjectPageQuery) =>
  http.get<ApiEnvelope<PageResult<ProjectItem>>>('/api/admin/projects/page', { params })
export const createProject = (data: ProjectForm) => http.post<ApiEnvelope<ProjectItem>>('/api/admin/projects', data)
export const updateProject = (id: number, data: ProjectForm) => http.put<ApiEnvelope<ProjectItem>>(`/api/admin/projects/${id}`, data)
export const deleteProject = (id: number) => http.delete<ApiEnvelope<string>>(`/api/admin/projects/${id}`)

export function getApiErrorMessage(error: unknown, fallback = '操作失败，请稍后重试'): string {
  const err = error as { response?: { data?: { message?: string } }; message?: string }
  return err?.response?.data?.message || err?.message || fallback
}
