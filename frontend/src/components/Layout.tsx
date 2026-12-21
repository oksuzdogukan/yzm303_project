import { NavLink, Outlet, useNavigate } from 'react-router'
import { setSession, useSession } from '../auth/session'
import { roleLabel } from '../labels'
import DevUserSwitcher from './DevUserSwitcher'
import { useNotifications } from '../notifications/useNotifications'

/** Top bar with the menu for the current role; pages render below it. */
export default function Layout() {
  const notifications = useNotifications()
  const session = useSession()
  const navigate = useNavigate()
  const role = session?.role
  // A real login carries a JWT; the dev user switcher uses the X-Dev-User header instead.
  const realLogin = Boolean(session?.headers.Authorization)

  function logout() {
    setSession(null)
    navigate('/login')
  }

  return (
    <>
      <header className="topbar">
        <NavLink to="/" className="brand">
          LocalReady
        </NavLink>
        <nav>
          {role && <NavLink to="/assessments">{role === 'SUPPLIER' ? 'My applications' : 'Applications'}</NavLink>}
          {role === 'BUYER' && <NavLink to="/criteria">Criteria</NavLink>}
          {role === 'SUPPLIER' && <NavLink to="/documents">My documents</NavLink>}
          {role && role !== 'SUPPLIER' && <NavLink to="/suppliers">Find suppliers</NavLink>}
          {role && role !== 'ADMIN' && <NavLink to="/team">My team</NavLink>}
          {role === 'ADMIN' && <NavLink to="/admin">Admin</NavLink>}
          {/* Dev-profile companies are not in the organizations table, so the page needs a real login. */}
          {realLogin && role && role !== 'ADMIN' && <NavLink to="/company">My company</NavLink>}
        </nav>
        <div className="topbar-user">
          {session && (
            <NavLink to="/notifications">
              Notifications
              {notifications.unread > 0 && <span className="badge badge-info unread-count">{notifications.unread} new</span>}
            </NavLink>
          )}
          {session && (
            <span>
              {session.label} <small>({roleLabel[session.role]})</small>
            </span>
          )}
          {realLogin && (
            <button className="secondary small" onClick={logout}>
              Log out
            </button>
          )}
          {!session && <NavLink to="/login">Log in</NavLink>}
          {!session && <NavLink to="/register">Register</NavLink>}
          <DevUserSwitcher />
        </div>
      </header>
      <main className="page">
        <Outlet context={notifications} />
      </main>
    </>
  )
}
