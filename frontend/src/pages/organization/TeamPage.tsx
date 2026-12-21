import { useState, type FormEvent } from 'react'
import { addReviewer, listOrganizationUsers, type NewReviewer } from '../../api/organization'
import { useSession } from '../../auth/session'
import ErrorMessage from '../../components/ErrorMessage'
import PrivacyNotice from '../../components/PrivacyNotice'
import { useLoad } from '../../useLoad'

const emptyReviewer: NewReviewer = { email: '', fullName: '', password: '' }

/** The users of my company. A buyer adds the reviewers who assess applications. */
export default function TeamPage() {
  const session = useSession()
  const [reload, setReload] = useState(0)
  const { data: users, error, loading } = useLoad(listOrganizationUsers, `${session?.label}:${reload}`)
  const [form, setForm] = useState<NewReviewer>(emptyReviewer)
  const [busy, setBusy] = useState(false)
  const [formError, setFormError] = useState<unknown>(null)
  const [added, setAdded] = useState<string | null>(null)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setFormError(null)
    setAdded(null)
    try {
      const reviewer = await addReviewer(form)
      setAdded(reviewer.email)
      setForm(emptyReviewer)
      setReload((n) => n + 1)
    } catch (e) {
      setFormError(e)
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <h1>My team</h1>
      <ErrorMessage error={error} />
      {loading && <p className="muted">Loading…</p>}
      {users && (
        <div className="table-scroll card">
          <table className="table">
            <thead>
              <tr>
                <th>Name</th>
                <th>E-mail</th>
                <th>Role</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td>{u.fullName}</td>
                  <td>{u.email}</td>
                  <td>{u.role}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {session?.role === 'BUYER' && (
        <section className="card">
          <h2>Add a reviewer</h2>
          <p className="muted">The reviewer logs in with this e-mail and first password. Pass the password on safely.</p>
          {added && <div className="alert alert-good">Reviewer {added} added.</div>}
          <ErrorMessage error={formError} />
          <form className="stack" onSubmit={submit}>
            <label>
              Full name
              <input
                required
                maxLength={150}
                value={form.fullName}
                onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              />
            </label>
            <label>
              E-mail
              <input
                type="email"
                required
                maxLength={255}
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
              />
            </label>
            <label>
              First password (at least 15 characters)
              <input
                type="password"
                required
                minLength={15}
                maxLength={72}
                autoComplete="new-password"
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
              />
            </label>
            <PrivacyNotice forOther />
            <button type="submit" disabled={busy}>
              Add reviewer
            </button>
          </form>
        </section>
      )}
    </>
  )
}
