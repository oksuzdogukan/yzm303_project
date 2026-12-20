import type { ReactNode } from 'react'
import { useSession } from '../auth/session'
import RequireLogin from './RequireLogin'

/**
 * Shows the page only to a logged-in buyer. The page is not even created for another role,
 * so it sends no request the backend would refuse. The backend still checks the role itself.
 */
export default function RequireBuyer({ children }: { children: ReactNode }) {
  const session = useSession()
  return (
    <RequireLogin>
      {session?.role === 'BUYER' ? children : <p className="muted">Only buyers can open this page.</p>}
    </RequireLogin>
  )
}
