import type { AssessmentStatus, ResultStatus } from '../api/assessments'
import type { DocumentStatus } from '../api/documents'
import { assessmentStatusLabel, documentStatusLabel, resultStatusLabel } from '../labels'

// Colour follows meaning: good = green, bad = red, waiting = amber, neutral = grey.
const assessmentTone: Record<AssessmentStatus, string> = {
  DRAFT: 'neutral',
  SUBMITTED: 'info',
  IN_REVIEW: 'info',
  CHANGES_REQUESTED: 'warn',
  QUALIFIED: 'good',
  NOT_QUALIFIED: 'bad',
  SUSPENDED: 'warn',
}

const resultTone: Record<ResultStatus, string> = {
  MET: 'good',
  NOT_MET: 'bad',
  MISSING: 'bad',
  PENDING_REVIEW: 'warn',
}

const documentTone: Record<DocumentStatus, string> = {
  VALID: 'good',
  EXPIRING_SOON: 'warn',
  EXPIRED: 'bad',
}

const resultIcon: Record<ResultStatus, string> = { MET: '✓', NOT_MET: '✗', MISSING: '!', PENDING_REVIEW: '?' }

export function AssessmentBadge({ status }: { status: AssessmentStatus }) {
  return <span className={`badge badge-${assessmentTone[status]}`}>{assessmentStatusLabel[status]}</span>
}

export function DocumentBadge({ status }: { status: DocumentStatus }) {
  return <span className={`badge badge-${documentTone[status]}`}>{documentStatusLabel[status]}</span>
}

export function ResultBadge({ status }: { status: ResultStatus }) {
  return (
    <span className={`badge badge-${resultTone[status]}`}>
      {resultIcon[status]} {resultStatusLabel[status]}
    </span>
  )
}
