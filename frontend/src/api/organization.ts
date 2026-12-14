import { apiGet, apiPost } from './client'

/** A user of the caller's own company (backend: organization.web.OrganizationUserController). */
export interface OrganizationUser {
  id: number
  email: string
  fullName: string
  role: string
}

export interface NewReviewer {
  email: string
  fullName: string
  password: string
}

export const listOrganizationUsers = () => apiGet<OrganizationUser[]>('/organization/users')

export const addReviewer = (reviewer: NewReviewer) =>
  apiPost<OrganizationUser>('/organization/users/reviewers', reviewer)
