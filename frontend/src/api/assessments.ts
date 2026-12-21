import { apiGet, apiPost } from './client'

// Same names as the backend enums (AssessmentStatus, ResultStatus, ResultSource).
export type AssessmentStatus =
  | 'DRAFT'
  | 'SUBMITTED'
  | 'IN_REVIEW'
  | 'CHANGES_REQUESTED'
  | 'QUALIFIED'
  | 'NOT_QUALIFIED'
  | 'SUSPENDED'
export type ResultStatus = 'MET' | 'NOT_MET' | 'MISSING' | 'PENDING_REVIEW'
export type ResultSource = 'AUTOMATIC' | 'REVIEWER'

export interface AssessmentSummary {
  id: number
  supplierId: number
  buyerOrganizationId: number
  /** Key for API calls only; show criteriaSetName and criteriaVersionNumber instead. */
  criteriaVersionId: number
  criteriaSetName: string
  criteriaVersionNumber: number
  status: AssessmentStatus
  qualified: boolean | null
  decidedAt: string | null
}

export interface CriterionRow {
  requirementId: number | null
  name: string
  ruleType: string
  mandatory: boolean
  weight: number
  status: ResultStatus
  reason: string
  requiredAction: string | null
  source: ResultSource
  automaticStatus: ResultStatus
  automaticReason: string
  overriddenBy: number | null
  overriddenAt: string | null
}

export interface DocumentSnapshot {
  documentId: number | null
  typeCode: string
  issueDate: string | null
  expiryDate: string | null
  sha256: string | null
}

export interface AssessmentDetail extends Omit<AssessmentSummary, 'qualified' | 'decidedAt'> {
  evaluatedAt: string | null
  changeRequestNote: string | null
  qualified: boolean | null
  decisionSummary: string | null
  decidedAt: string | null
  suspendReason: string | null
  criteria: CriterionRow[]
  documents: DocumentSnapshot[]
}

export interface HistoryEntry {
  at: string
  actorId: number | null
  action: string
  details: string | null
}

export const listAssessments = () => apiGet<AssessmentSummary[]>('/assessments')
export const getAssessment = (id: number) => apiGet<AssessmentDetail>(`/assessments/${id}`)
export const getHistory = (id: number) => apiGet<HistoryEntry[]>(`/assessments/${id}/history`)

export const applyTo = (criteriaVersionId: number) =>
  apiPost<AssessmentDetail>('/assessments', { criteriaVersionId })

/** Actions without a body: submit, resubmit, reopen, start-review, evaluate, decide. */
export type SimpleAction = 'submit' | 'resubmit' | 'reopen' | 'start-review' | 'evaluate' | 'decide'
export const runAction = (id: number, action: SimpleAction) =>
  apiPost<AssessmentDetail>(`/assessments/${id}/${action}`)

export const overrideResult = (
  id: number,
  requirementId: number,
  body: { status: ResultStatus; reason: string; requiredAction?: string },
) => apiPost<AssessmentDetail>(`/assessments/${id}/criteria/${requirementId}/override`, body)

export const requestChanges = (id: number, note: string) =>
  apiPost<AssessmentDetail>(`/assessments/${id}/request-changes`, { note })
