import { useEffect, useState } from 'react'
import { listDevUsers, type DevUser } from '../api/dev'
import { getSession, setSession, useSession } from '../auth/session'

/**
 * DEV ONLY: pick a demo user instead of logging in. Works only when the backend runs with
 * the "dev" profile; otherwise /api/dev/users does not exist and nothing is shown.
 * Remove when the real login page is in place.
 */
export default function DevUserSwitcher() {
  const session = useSession()
  const [users, setUsers] = useState<DevUser[]>([])

  useEffect(() => {
    listDevUsers()
      .then((list) => {
        setUsers(list)
        // A session saved earlier may carry an old label (e.g. before the demo data changed):
        // refresh it from the backend so the top bar always shows the current name.
        const saved = getSession()
        const match = list.find((u) => saved?.headers['X-Dev-User'] === u.header)
        if (saved && match && (match.label !== saved.label || match.role !== saved.role)) {
          setSession({ ...saved, label: match.label, role: match.role })
        }
      })
      .catch(() => setUsers([]))
  }, [])

  if (users.length === 0) return null

  const selected = users.find((u) => session?.headers['X-Dev-User'] === u.header)?.header ?? ''

  return (
    <label className="dev-switcher">
      <span>Demo user</span>
      <select
        value={selected}
        onChange={(e) => {
          const user = users.find((u) => u.header === e.target.value)
          setSession(user ? { label: user.label, role: user.role, headers: { 'X-Dev-User': user.header } } : null)
        }}
      >
        <option value="">— choose —</option>
        {users.map((u) => (
          <option key={u.header} value={u.header}>
            {u.label}
          </option>
        ))}
      </select>
    </label>
  )
}
