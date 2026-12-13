import { useState, type FormEvent } from 'react'
import { overrideResult, type AssessmentDetail, type CriterionRow, type ResultStatus } from '../../api/assessments'
import ErrorMessage from '../../components/ErrorMessage'
import { ResultBadge } from '../../components/StatusBadge'
import { formatDateTime, resultStatusLabel } from '../../labels'

interface Props {
  assessmentId: number
  criteria: CriterionRow[]
  editable: boolean
  onChanged: (fresh: AssessmentDetail) => void
}

/**
 * One row per criterion. When a reviewer changed a result, the automatic one is still shown
 * under it, so everyone sees what was changed and why.
 */
export default function CriteriaTable({ assessmentId, criteria, editable, onChanged }: Props) {
  const [editing, setEditing] = useState<number | null>(null)

  return (
    <table className="table">
      <thead>
        <tr>
          <th>Criterion</th>
          <th>Result</th>
          <th>Reason</th>
          {editable && <th />}
        </tr>
      </thead>
      <tbody>
        {criteria.map((c) => (
          <tr key={c.requirementId ?? c.name}>
            <td>
              {c.name}
              <div className="muted">
                {c.mandatory ? 'Mandatory' : 'Optional'} · weight {c.weight}
              </div>
            </td>
            <td>
              <ResultBadge status={c.status} />
            </td>
            <td>
              {c.source === 'REVIEWER' && <strong>Reviewer: </strong>}
              {c.reason}
              {c.source === 'REVIEWER' && (
                <div className="muted">
                  Automatic result: {resultStatusLabel[c.automaticStatus]} — {c.automaticReason}
                  <br />
                  Changed by user {c.overriddenBy}, {formatDateTime(c.overriddenAt)}
                </div>
              )}
              {editing === c.requirementId && c.requirementId !== null && (
                <OverrideForm
                  assessmentId={assessmentId}
                  requirementId={c.requirementId}
                  onDone={(fresh) => {
                    setEditing(null)
                    onChanged(fresh)
                  }}
                  onCancel={() => setEditing(null)}
                />
              )}
            </td>
            {editable && (
              <td>
                {editing !== c.requirementId && c.requirementId !== null && (
                  <button className="secondary small" onClick={() => setEditing(c.requirementId)}>
                    {c.status === 'PENDING_REVIEW' ? 'Assess' : 'Override'}
                  </button>
                )}
              </td>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  )
}

const choices: ResultStatus[] = ['MET', 'NOT_MET', 'MISSING']

function OverrideForm(props: {
  assessmentId: number
  requirementId: number
  onDone: (fresh: AssessmentDetail) => void
  onCancel: () => void
}) {
  const [status, setStatus] = useState<ResultStatus>('MET')
  const [reason, setReason] = useState('')
  const [requiredAction, setRequiredAction] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      props.onDone(
        await overrideResult(props.assessmentId, props.requirementId, {
          status,
          reason,
          requiredAction: requiredAction || undefined,
        }),
      )
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="stack override-form" onSubmit={submit}>
      <label>
        Result
        <select value={status} onChange={(e) => setStatus(e.target.value as ResultStatus)}>
          {choices.map((s) => (
            <option key={s} value={s}>
              {resultStatusLabel[s]}
            </option>
          ))}
        </select>
      </label>
      <label>
        Reason (required)
        <textarea required maxLength={2000} value={reason} onChange={(e) => setReason(e.target.value)} />
      </label>
      {status !== 'MET' && (
        <label>
          What the supplier should do
          <input maxLength={2000} value={requiredAction} onChange={(e) => setRequiredAction(e.target.value)} />
        </label>
      )}
      <div className="button-row">
        <button type="submit" disabled={busy || !reason.trim()}>
          Save
        </button>
        <button type="button" className="secondary" onClick={props.onCancel}>
          Cancel
        </button>
      </div>
      <ErrorMessage error={error} />
    </form>
  )
}
