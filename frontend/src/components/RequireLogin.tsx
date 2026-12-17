import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { useSession } from '../auth/session'

/** Shows the page only to a logged-in user. */
export default function RequireLogin({ children }: { children: ReactNode }) {
  const session = useSession()
  if (!session) {
    return (
      <section className="card">
        <h1>Login required</h1>
        <p>
          <Link to="/login">Log in</Link> to see this page. (In development: pick a demo user at the top right.)
        </p>
      </section>
    )
  }
  return <>{children}</>
}
