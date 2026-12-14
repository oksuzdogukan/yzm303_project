import type { AssessmentStatus, ResultStatus } from '../api/assessments'
import { assessmentStatusLabel, resultStatusLabel } from '../labels'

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

const resultIcon: Record<ResultStatus, string> = { MET: '✓', NOT_MET: '✗', MISSING: '!', PENDING_REVIEW: '?' }

export function AssessmentBadge({ status }: { status: AssessmentStatus }) {
  return <span className={`badge badge-${assessmentTone[status]}`}>{assessmentStatusLabel[status]}</span>
}

export function ResultBadge({ status }: { status: ResultStatus }) {
  return (
    <span className={`badge badge-${resultTone[status]}`}>
      {resultIcon[status]} {resultStatusLabel[status]}
    </span>
  )
}
