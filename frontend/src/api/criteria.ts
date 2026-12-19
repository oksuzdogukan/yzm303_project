import { apiDelete, apiGet, apiPost, apiPut } from './client'

/** A criteria set a supplier may apply to now: its latest published version, set not archived. */
export interface OpenCriteriaSet {
  id: number
  buyerOrganizationId: number
  name: string
  description: string
  latestPublishedVersionId: number
  versionNumber: number
}

/** A criteria set of the logged-in buyer's company. */
export interface CriteriaSetSummary {
  id: number
  name: string
  description: string
  archived: boolean
  latestPublishedVersionId: number | null
}

/** Supplier only. */
export const listOpenCriteriaSets = () => apiGet<OpenCriteriaSet[]>('/criteria-sets?open=true')

/** Buyer only: the company's own sets. */
export const listOwnCriteriaSets = () => apiGet<CriteriaSetSummary[]>('/criteria-sets')

// ---- Buyer: defining criteria (backend: criteria.web.CriteriaController) ----------------------

/** The rule types of the rule engine (evaluation.RuleType). A new type also needs a form in RequirementForm. */
export type RuleType = 'DOCUMENT_VALID' | 'MIN_EXPERIENCE_YEARS' | 'MANUAL_CHECK'

/** A published version can no longer change; a new draft copies it. */
export type VersionStatus = 'DRAFT' | 'PUBLISHED'

export interface CriteriaVersionSummary {
  id: number
  versionNumber: number
  status: VersionStatus
  createdAt: string
  publishedAt: string | null
}

export interface Requirement {
  id: number
  name: string
  description: string | null
  ruleType: RuleType
  params: Record<string, unknown>
  mandatory: boolean
  weight: number
  displayOrder: number
}

export interface CriteriaVersionDetail extends CriteriaVersionSummary {
  requirements: Requirement[]
}

/** What the buyer fills in for one requirement. The backend checks the parameters of each rule type. */
export interface RequirementInput {
  name: string
  description: string
  ruleType: RuleType
  params: Record<string, unknown>
  mandatory: boolean
  weight: number
}

interface Created {
  id: number
}

const set = (setId: number) => `/criteria-sets/${setId}`
const version = (setId: number, versionId: number) => `${set(setId)}/versions/${versionId}`

/** Creates the set with an empty draft version 1. */
export const createCriteriaSet = (name: string, description: string) =>
  apiPost<Created>('/criteria-sets', { name, description })

export const getCriteriaSet = (setId: number) => apiGet<CriteriaSetSummary>(set(setId))

export const listVersions = (setId: number) => apiGet<CriteriaVersionSummary[]>(`${set(setId)}/versions`)

export const getVersion = (setId: number, versionId: number) =>
  apiGet<CriteriaVersionDetail>(version(setId, versionId))

/** A new draft that copies the latest published version. */
export const createDraft = (setId: number) => apiPost<Created>(`${set(setId)}/versions`)

export const addRequirement = (setId: number, versionId: number, input: RequirementInput) =>
  apiPost<Created>(`${version(setId, versionId)}/requirements`, input)

export const replaceRequirement = (setId: number, versionId: number, requirementId: number, input: RequirementInput) =>
  apiPut<void>(`${version(setId, versionId)}/requirements/${requirementId}`, input)

export const removeRequirement = (setId: number, versionId: number, requirementId: number) =>
  apiDelete(`${version(setId, versionId)}/requirements/${requirementId}`)

export const publishVersion = (setId: number, versionId: number) => apiPost<void>(`${version(setId, versionId)}/publish`)

/** Suppliers can no longer apply to an archived set. */
export const archiveCriteriaSet = (setId: number) => apiPost<void>(`${set(setId)}/archive`)
