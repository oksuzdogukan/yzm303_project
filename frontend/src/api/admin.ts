import { apiGet, apiPost } from './client'
import type { Role } from '../auth/session'

/** Backend: organization.web.AdminController. Only the admin may call these. */
export interface AdminCompany {
  id: number
  name: string
  type: 'SUPPLIER' | 'BUYER'
  sector: string | null
  city: string | null
  foundedYear: number | null
  userCount: number
}

export interface AdminUser {
  id: number
  email: string
  fullName: string
  role: Role
  organizationId: number | null
  organizationName: string | null
  enabled: boolean
}

export const listCompanies = () => apiGet<AdminCompany[]>('/admin/companies')
export const listUsers = () => apiGet<AdminUser[]>('/admin/users')
export const disableUser = (id: number) => apiPost<AdminUser>(`/admin/users/${id}/disable`)
export const enableUser = (id: number) => apiPost<AdminUser>(`/admin/users/${id}/enable`)
