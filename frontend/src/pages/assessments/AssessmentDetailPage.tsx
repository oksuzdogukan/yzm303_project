import { useState } from 'react'
import { useParams } from 'react-router'
import {
  getAssessment,
  getHistory,
  runAction,
  type AssessmentDetail,
  type DocumentSnapshot,
  type SimpleAction,
} from '../../api/assessments'
import { downloadDocument, getDocument } from '../../api/documents'
import { useSession } from '../../auth/session'
import ErrorMessage from '../../components/ErrorMessage'
import { AssessmentBadge } from '../../components/StatusBadge'
import { auditActionLabel, formatDate, formatDateTime } from '../../labels'
import { useLoad } from '../../useLoad'
import CriteriaTable from './CriteriaTable'
import RequestChangesForm from './RequestChangesForm'

/**
 * The explained decision screen (guide 3.2): every criterion with its result and reason,
 * the documents the evaluation used, and the actions the current user may take now.
 * The backend checks every action again; hiding a button is only for convenience.
 */
export default function AssessmentDetailPage() {
  const id = Number(useParams().id)
  const session = useSession()
  const { data: assessment, setData, error, loading } = useLoad(() => getAssessment(id), `${id}|${session?.label}`)
  const [actionError, setActionError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)

  if (loading && !assessment) return <p>Loading…</p>
  if (!assessment) return <ErrorMessage error={error} />

  const role = session?.role
  const isReviewer = role === 'REVIEWER'
  const canEditResults = isReviewer && assessment.status === 'IN_REVIEW'

  /** Runs an action and shows the fresh assessment the backend returns. */
  async function act(run: () => Promise<AssessmentDetail>) {
    setBusy(true)
    setActionError(null)
    try {
      setData(await run())
    } catch (e) {
      setActionError(e)
    } finally {
      setBusy(false)
    }
  }
  const simple = (action: SimpleAction) => () => act(() => runAction(id, action))

  const pending = assessment.criteria.filter((c) => c.status === 'PENDING_REVIEW').length
  const todo = assessment.criteria.filter((c) => c.status !== 'MET' && c.requiredAction)

  return (
    <>
      <div className="title-row">
        <h1>Application #{assessment.id}</h1>
        <AssessmentBadge status={assessment.status} />
      </div>
      <p className="muted">
        Supplier {assessment.supplierId} · Criteria: {assessment.criteriaSetName} v{assessment.criteriaVersionNumber} · Last evaluated{' '}
        {formatDateTime(assessment.evaluatedAt)}
      </p>

      {assessment.decisionSummary && assessment.qualified !== null && (
        <div className={`alert ${assessment.qualified ? 'alert-good' : 'alert-bad'}`}>
          <strong>Decision:</strong> {assessment.decisionSummary}
          <small> ({formatDateTime(assessment.decidedAt)})</small>
        </div>
      )}
      {assessment.status === 'CHANGES_REQUESTED' && assessment.changeRequestNote && (
        <div className="alert alert-warn">
          <strong>Changes requested:</strong> {assessment.changeRequestNote}
        </div>
      )}
      {assessment.suspendReason && (
        <div className="alert alert-warn">
          <strong>Suspended:</strong> {assessment.suspendReason}
        </div>
      )}

      <ActionBar
        assessment={assessment}
        role={role}
        busy={busy}
        pending={pending}
        simple={simple}
        onRequestChanges={(run) => act(run)}
      />
      <ErrorMessage error={actionError} />

      <h2>Criteria</h2>
      {assessment.criteria.length === 0 ? (
        <p className="muted">The automatic evaluation has not been run yet.</p>
      ) : (
        <CriteriaTable assessmentId={id} criteria={assessment.criteria} editable={canEditResults} onChanged={setData} />
      )}

      {todo.length > 0 && (
        <>
          <h2>What to do next</h2>
          <ul>
            {todo.map((c) => (
              <li key={c.requirementId ?? c.name}>
                <strong>{c.name}:</strong> {c.requiredAction}
              </li>
            ))}
          </ul>
        </>
      )}

      {assessment.documents.length > 0 && <EvaluatedDocuments documents={assessment.documents} />}

      {role && role !== 'SUPPLIER' && <History id={id} reloadKey={assessment.status + assessment.criteria.length} />}
    </>
  )
}

/** The documents behind the results. Both sides may open exactly these files (the backend enforces it). */
function EvaluatedDocuments({ documents }: { documents: DocumentSnapshot[] }) {
  const [error, setError] = useState<unknown>(null)

  async function download(documentId: number) {
    setError(null)
    try {
      await downloadDocument(await getDocument(documentId))
    } catch (e) {
      setError(e)
    }
  }

  return (
    <>
      <h2>Documents used in the evaluation</h2>
      <p className="muted">A copy taken at evaluation time. It does not change when the supplier uploads new documents later.</p>
      <ErrorMessage error={error} />
      <table className="table">
        <thead>
          <tr>
            <th>Document type</th>
            <th>Issued</th>
            <th>Expires</th>
            <th>File</th>
            <th>File digest</th>
          </tr>
        </thead>
        <tbody>
          {documents.map(({ documentId, typeCode, issueDate, expiryDate, sha256 }, i) => (
            <tr key={i}>
              <td>{typeCode}</td>
              <td>{formatDate(issueDate)}</td>
              <td>{formatDate(expiryDate)}</td>
              <td>
                {documentId === null ? (
                  '—'
                ) : (
                  <button className="secondary small" onClick={() => download(documentId)} aria-label={`Download ${typeCode}`}>
                    Download
                  </button>
                )}
              </td>
              <td className="mono">{sha256 ? sha256.slice(0, 16) : '—'}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  )
}

interface ActionBarProps {
  assessment: AssessmentDetail
  role: string | undefined
  busy: boolean
  pending: number
  simple: (action: SimpleAction) => () => void
  onRequestChanges: (run: () => Promise<AssessmentDetail>) => void
}

/** Buttons for what the current role may do in the current status (same table as the backend). */
function ActionBar({ assessment, role, busy, pending, simple, onRequestChanges }: ActionBarProps) {
  const { status } = assessment
  const buttons: { label: string; onClick: () => void; disabled?: boolean; hint?: string }[] = []

  if (role === 'SUPPLIER') {
    if (status === 'DRAFT') buttons.push({ label: 'Submit application', onClick: simple('submit') })
    if (status === 'CHANGES_REQUESTED') buttons.push({ label: 'Resubmit', onClick: simple('resubmit') })
    if (status === 'SUSPENDED') buttons.push({ label: 'Document renewed, review again', onClick: simple('reopen') })
  }
  if (role === 'REVIEWER') {
    if (status === 'SUBMITTED') buttons.push({ label: 'Start review', onClick: simple('start-review') })
    if (status === 'IN_REVIEW') {
      buttons.push({ label: 'Run automatic evaluation', onClick: simple('evaluate') })
      const notEvaluated = !assessment.evaluatedAt
      buttons.push({
        label: 'Decide',
        onClick: simple('decide'),
        disabled: notEvaluated || pending > 0,
        hint: notEvaluated
          ? 'Run the automatic evaluation first'
          : pending > 0
            ? `${pending} criteria awaiting the reviewer`
            : undefined,
      })
    }
  }

  const showRequestChanges = role === 'REVIEWER' && status === 'IN_REVIEW'
  if (buttons.length === 0 && !showRequestChanges) return null

  return (
    <section className="card actions">
      <div className="button-row">
        {buttons.map((b) => (
          <button key={b.label} onClick={b.onClick} disabled={busy || b.disabled} title={b.hint}>
            {b.label}
          </button>
        ))}
        {buttons.find((b) => b.hint) && <span className="muted">{buttons.find((b) => b.hint)?.hint}</span>}
      </div>
      {showRequestChanges && <RequestChangesForm assessmentId={assessment.id} busy={busy} onSubmit={onRequestChanges} />}
    </section>
  )
}

/** Audit trail; visible to the buyer side only (the backend enforces this). */
function History({ id, reloadKey }: { id: number; reloadKey: string }) {
  const { data, error } = useLoad(() => getHistory(id), `${id}|${reloadKey}`)
  return (
    <>
      <h2>History</h2>
      <ErrorMessage error={error} />
      {data && (
        <ol className="history">
          {data.map((entry, i) => (
            <li key={i}>
              <span className="muted">{formatDateTime(entry.at)}</span> ·{' '}
              {auditActionLabel[entry.action] ?? entry.action}
              {entry.actorId !== null ? ` · user ${entry.actorId}` : ' · system'}
              {entry.details && <div className="muted">{entry.details}</div>}
            </li>
          ))}
        </ol>
      )}
    </>
  )
}
