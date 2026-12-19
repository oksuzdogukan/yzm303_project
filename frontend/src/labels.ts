import type { AssessmentStatus, ResultStatus } from './api/assessments'
import type { RuleType, VersionStatus } from './api/criteria'
import type { DocumentStatus } from './api/documents'
import type { Role } from './auth/session'

// English UI texts for backend enum values, kept in one place.

export const assessmentStatusLabel: Record<AssessmentStatus, string> = {
  DRAFT: 'Draft',
  SUBMITTED: 'Submitted',
  IN_REVIEW: 'In review',
  CHANGES_REQUESTED: 'Changes requested',
  QUALIFIED: 'Qualified',
  NOT_QUALIFIED: 'Not qualified',
  SUSPENDED: 'Suspended',
}

export const resultStatusLabel: Record<ResultStatus, string> = {
  MET: 'Met',
  NOT_MET: 'Not met',
  MISSING: 'Missing',
  PENDING_REVIEW: 'Awaiting reviewer',
}

export const documentStatusLabel: Record<DocumentStatus, string> = {
  VALID: 'Valid',
  EXPIRING_SOON: 'Expiring soon',
  EXPIRED: 'Expired',
}

export const ruleTypeLabel: Record<RuleType, string> = {
  DOCUMENT_VALID: 'Valid document',
  MIN_EXPERIENCE_YEARS: 'Minimum years of experience',
  MANUAL_CHECK: 'Checked by a reviewer',
}

export const versionStatusLabel: Record<VersionStatus, string> = {
  DRAFT: 'Draft',
  PUBLISHED: 'Published',
}

export const roleLabel: Record<Role, string> = {
  SUPPLIER: 'Supplier',
  BUYER: 'Buyer',
  REVIEWER: 'Reviewer',
  ADMIN: 'Admin',
}

export const auditActionLabel: Record<string, string> = {
  CREATED: 'Application created',
  SUBMITTED: 'Submitted',
  RESUBMITTED: 'Resubmitted',
  REVIEW_STARTED: 'Review started',
  EVALUATED: 'Automatic evaluation run',
  RESULT_OVERRIDDEN: 'Result overridden',
  CHANGES_REQUESTED: 'Missing documents requested',
  DECIDED: 'Decision made',
  SUSPENDED: 'Suspended',
  REVIEW_REOPENED: 'Review reopened',
}

/** "2027-08-14" -> "14/08/2027". Date-only values are not passed to Date, so no time zone can shift the day. */
export function formatDate(value: string | null): string {
  if (!value) return '—'
  const [year, month, day] = value.slice(0, 10).split('-')
  return `${day}/${month}/${year}`
}

export function formatDateTime(value: string | null): string {
  if (!value) return '—'
  return new Date(value).toLocaleString('en-GB', { dateStyle: 'short', timeStyle: 'short' })
}
