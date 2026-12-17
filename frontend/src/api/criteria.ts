import { apiGet } from './client'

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
