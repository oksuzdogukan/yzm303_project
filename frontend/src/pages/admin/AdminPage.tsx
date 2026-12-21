import { useState } from 'react'
import { disableUser, enableUser, listCompanies, listUsers, type AdminUser } from '../../api/admin'
import { useSession } from '../../auth/session'
import ErrorMessage from '../../components/ErrorMessage'
import { roleLabel } from '../../labels'
import { useLoad } from '../../useLoad'

/**
 * The admin's overview (guide §1.3): every company and every user.
 * A disabled user can no longer log in and gets no notifications.
 */
export default function AdminPage() {
  const session = useSession()
  const [reload, setReload] = useState(0)
  const key = `${session?.label}:${reload}`
  const companies = useLoad(listCompanies, key)
  const users = useLoad(listUsers, key)
  const [busyId, setBusyId] = useState<number | null>(null)
  const [actionError, setActionError] = useState<unknown>(null)

  async function toggle(user: AdminUser) {
    setBusyId(user.id)
    setActionError(null)
    try {
      await (user.enabled ? disableUser(user.id) : enableUser(user.id))
      setReload((n) => n + 1)
    } catch (e) {
      setActionError(e)
    } finally {
      setBusyId(null)
    }
  }

  return (
    <>
      <h1>Admin</h1>

      <section className="card">
        <h2>Users</h2>
        <p className="muted">
          A disabled user can no longer log in. A token issued before stays valid until it expires (at most 60
          minutes).
        </p>
        <ErrorMessage error={users.error ?? actionError} />
        {users.loading && <p className="muted">Loading…</p>}
        {users.data && (
          <div className="table-scroll">
            <table className="table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>E-mail</th>
                  <th>Role</th>
                  <th>Company</th>
                  <th>Status</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {users.data.map((u) => (
                  <tr key={u.id}>
                    <td>{u.fullName}</td>
                    <td>{u.email}</td>
                    <td>{roleLabel[u.role]}</td>
                    <td>{u.organizationName ?? '—'}</td>
                    <td>
                      <span className={u.enabled ? 'badge badge-good' : 'badge badge-neutral'}>
                        {u.enabled ? 'Active' : 'Disabled'}
                      </span>
                    </td>
                    <td>
                      <button className="secondary small" disabled={busyId === u.id} onClick={() => toggle(u)}>
                        {u.enabled ? 'Disable' : 'Enable'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="card">
        <h2>Companies</h2>
        <ErrorMessage error={companies.error} />
        {companies.loading && <p className="muted">Loading…</p>}
        {companies.data && (
          <div className="table-scroll">
            <table className="table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Type</th>
                  <th>Sector</th>
                  <th>City</th>
                  <th>Founded</th>
                  <th>Users</th>
                </tr>
              </thead>
              <tbody>
                {companies.data.map((c) => (
                  <tr key={c.id}>
                    <td>{c.name}</td>
                    <td>{c.type === 'SUPPLIER' ? 'Supplier' : 'Buyer'}</td>
                    <td>{c.sector ?? '—'}</td>
                    <td>{c.city ?? '—'}</td>
                    <td>{c.foundedYear ?? '—'}</td>
                    <td>{c.userCount}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  )
}
