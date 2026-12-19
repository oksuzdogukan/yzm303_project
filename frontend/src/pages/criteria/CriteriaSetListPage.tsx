import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { createCriteriaSet, listOwnCriteriaSets, type CriteriaSetSummary } from '../../api/criteria'
import { useSession } from '../../auth/session'
import ErrorMessage from '../../components/ErrorMessage'
import { useLoad } from '../../useLoad'

/** A buyer's criteria sets. Suppliers apply to the latest published version of a set. */
export default function CriteriaSetListPage() {
  const session = useSession()
  const { data: sets, error, loading } = useLoad(listOwnCriteriaSets, session?.label ?? '')

  if (session?.role !== 'BUYER') {
    return <p className="muted">Only buyers define criteria sets.</p>
  }

  return (
    <>
      <h1>Criteria sets</h1>
      <ErrorMessage error={error} />
      {loading && <p className="muted">Loading…</p>}
      {sets && sets.length === 0 && <p className="muted">No criteria sets yet. Create the first one below.</p>}
      {sets && sets.length > 0 && (
        <div className="table-scroll card">
          <table className="table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Description</th>
                <th>Open to suppliers</th>
              </tr>
            </thead>
            <tbody>
              {sets.map((s) => (
                <tr key={s.id}>
                  <td>
                    <Link to={`/criteria/${s.id}`}>{s.name}</Link>
                  </td>
                  <td>{s.description}</td>
                  <td>{openLabel(s)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <NewSetForm />
    </>
  )
}

function openLabel(set: CriteriaSetSummary): string {
  if (set.archived) return 'No (archived)'
  return set.latestPublishedVersionId ? 'Yes' : 'Not yet (no published version)'
}

function NewSetForm() {
  const navigate = useNavigate()
  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<unknown>(null)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const created = await createCriteriaSet(name, description)
      navigate(`/criteria/${created.id}`)
    } catch (e) {
      setError(e)
      setBusy(false)
    }
  }

  return (
    <section className="card">
      <h2>New criteria set</h2>
      <p className="muted">It starts with an empty draft version. Add requirements, then publish it.</p>
      <ErrorMessage error={error} />
      <form className="stack" onSubmit={submit}>
        <label>
          Name
          <input required maxLength={200} value={name} onChange={(e) => setName(e.target.value)} />
        </label>
        <label>
          Description (optional)
          <input value={description} onChange={(e) => setDescription(e.target.value)} />
        </label>
        <button type="submit" disabled={busy}>
          Create criteria set
        </button>
      </form>
    </section>
  )
}
