import { apiGet, apiPost, apiPut } from './client'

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

/** The caller's own company (backend: organization.web.OrganizationProfileController). */
export interface CompanyProfile {
  id: number
  name: string
  type: 'SUPPLIER' | 'BUYER'
  sector: string | null
  city: string | null
  /** The rule engine counts years of experience from this year. */
  foundedYear: number | null
  employeeCount: number | null
}

export type CompanyProfileInput = Omit<CompanyProfile, 'id' | 'type'>

export const getCompanyProfile = () => apiGet<CompanyProfile>('/organization/profile')

export const updateCompanyProfile = (profile: CompanyProfileInput) =>
  apiPut<CompanyProfile>('/organization/profile', profile)
