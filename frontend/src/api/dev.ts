import { apiGet } from './client'
import type { Role } from '../auth/session'

/** Demo users; the endpoint exists only when the backend runs with the "dev" profile. */
export interface DevUser {
  label: string
  role: Role
  header: string
}

export const listDevUsers = () => apiGet<DevUser[]>('/dev/users')
