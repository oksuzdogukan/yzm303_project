import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { applyTo, listAssessments } from '../../api/assessments'
import { useSession } from '../../auth/session'
import { AssessmentBadge } from '../../components/StatusBadge'
import ErrorMessage from '../../components/ErrorMessage'
import { formatDateTime } from '../../labels'
import { useLoad } from '../../useLoad'

/** Suppliers see their own applications; buyers and reviewers their company's. */
export default function AssessmentListPage() {
  const session = useSession()
  const { data, error, loading } = useLoad(listAssessments, session?.label ?? '')
  const isSupplier = session?.role === 'SUPPLIER'

  return (
    <>
      <h1>{isSupplier ? 'My applications' : 'Applications'}</h1>
      {isSupplier && <ApplyForm />}
      <ErrorMessage error={error} />
      {loading && <p>Loading…</p>}
      {data && data.length === 0 && <p className="muted">No applications yet.</p>}
      {data && data.length > 0 && (
        <table className="table">
          <thead>
            <tr>
              <th>No.</th>
              {!isSupplier && <th>Supplier</th>}
              <th>Criteria version</th>
              <th>Status</th>
              <th>Decided</th>
            </tr>
          </thead>
          <tbody>
            {data.map((a) => (
              <tr key={a.id}>
                <td>
                  <Link to={`/assessments/${a.id}`}>#{a.id}</Link>
                </td>
                {!isSupplier && <td>{a.supplierId}</td>}
                <td>v{a.criteriaVersionId}</td>
                <td>
                  <AssessmentBadge status={a.status} />
                </td>
                <td>{formatDateTime(a.decidedAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </>
  )
}

function ApplyForm() {
  const navigate = useNavigate()
  const [versionId, setVersionId] = useState('')
  const [error, setError] = useState<unknown>(null)
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const created = await applyTo(Number(versionId))
      navigate(`/assessments/${created.id}`)
    } catch (e) {
      setError(e)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="card inline-form" onSubmit={submit}>
      <label>
        Criteria version to apply for
        <input
          type="number"
          min={1}
          required
          value={versionId}
          onChange={(e) => setVersionId(e.target.value)}
          placeholder="e.g. 20"
        />
      </label>
      <button type="submit" disabled={busy}>
        Create application
      </button>
      <ErrorMessage error={error} />
    </form>
  )
}
