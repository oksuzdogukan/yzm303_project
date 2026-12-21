import type { ReactNode } from 'react'
import { useSession } from '../auth/session'
import RequireLogin from './RequireLogin'

/** Shows the page only to the admin. The backend still checks the role itself. */
export default function RequireAdmin({ children }: { children: ReactNode }) {
  const session = useSession()
  return (
    <RequireLogin>
      {session?.role === 'ADMIN' ? children : <p className="muted">Only the admin can open this page.</p>}
    </RequireLogin>
  )
}
