import { apiPost } from './client'
import type { Role, Session } from '../auth/session'

/** What POST /api/auth/login and /register answer about the user (backend: auth.UserResponse). */
export interface UserInfo {
  id: number
  email: string
  fullName: string
  role: Role
  organizationId: number | null
}

interface LoginResponse {
  token: string
  tokenType: string
  user: UserInfo
}

export interface RegisterForm {
  email: string
  password: string
  fullName: string
  role: 'SUPPLIER' | 'BUYER' // reviewers are added by their buyer, the admin is created at startup
  organizationName: string
}

/** Logs in and returns the session to store: the JWT goes into every later request. */
export async function login(email: string, password: string): Promise<Session> {
  const response = await apiPost<LoginResponse>('/auth/login', { email, password })
  return {
    label: response.user.fullName,
    role: response.user.role,
    headers: { Authorization: `${response.tokenType} ${response.token}` },
  }
}

/** Creates the account and the company, then logs in with the same password. */
export async function register(form: RegisterForm): Promise<Session> {
  await apiPost<UserInfo>('/auth/register', form)
  return login(form.email, form.password)
}
