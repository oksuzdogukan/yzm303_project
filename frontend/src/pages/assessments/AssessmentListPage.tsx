import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { applyTo, listAssessments } from '../../api/assessments'
import { listOpenCriteriaSets } from '../../api/criteria'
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
              <th>Criteria</th>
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
                <td>
                  {a.criteriaSetName} v{a.criteriaVersionNumber}
                </td>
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

/** Only open criteria sets are offered: their latest published version (issue #12). */
function ApplyForm() {
  const navigate = useNavigate()
  const session = useSession()
  const openSets = useLoad(listOpenCriteriaSets, session?.label ?? '')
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
        Criteria set to apply for
        <select required value={versionId} onChange={(e) => setVersionId(e.target.value)}>
          <option value="">{openSets.loading ? 'Loading…' : 'Choose a criteria set'}</option>
          {openSets.data?.map((set) => (
            <option key={set.id} value={set.latestPublishedVersionId}>
              {set.name} (v{set.versionNumber})
            </option>
          ))}
        </select>
      </label>
      <button type="submit" disabled={busy || !versionId}>
        Create application
      </button>
      {openSets.data?.length === 0 && <p className="muted">No criteria set is open for applications.</p>}
      <ErrorMessage error={openSets.error ?? error} />
    </form>
  )
}
