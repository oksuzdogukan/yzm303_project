import { NavLink, Outlet } from 'react-router'
import { useSession } from '../auth/session'
import { roleLabel } from '../labels'
import DevUserSwitcher from './DevUserSwitcher'
import { useNotifications } from '../notifications/useNotifications'

/** Top bar with the menu for the current role; pages render below it. */
export default function Layout() {
  const notifications = useNotifications()
  const session = useSession()
  const role = session?.role

  return (
    <>
      <header className="topbar">
        <NavLink to="/" className="brand">
          LocalReady
        </NavLink>
        <nav>
          {role && <NavLink to="/assessments">{role === 'SUPPLIER' ? 'My applications' : 'Applications'}</NavLink>}
          {role && role !== 'SUPPLIER' && <NavLink to="/suppliers">Find suppliers</NavLink>}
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
          <DevUserSwitcher />
        </div>
      </header>
      <main className="page">
        <Outlet context={notifications} />
      </main>
    </>
  )
}
