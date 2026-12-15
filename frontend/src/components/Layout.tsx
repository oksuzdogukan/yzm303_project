import { NavLink, Outlet } from 'react-router'
import { useSession } from '../auth/session'
import { roleLabel } from '../labels'
import DevUserSwitcher from './DevUserSwitcher'

/** Top bar with the menu for the current role; pages render below it. */
export default function Layout() {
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
          {role === 'SUPPLIER' && <NavLink to="/documents">My documents</NavLink>}
          {role && role !== 'SUPPLIER' && <NavLink to="/suppliers">Find suppliers</NavLink>}
        </nav>
        <div className="topbar-user">
          {session && (
            <span>
              {session.label} <small>({roleLabel[session.role]})</small>
            </span>
          )}
          <DevUserSwitcher />
        </div>
      </header>
      <main className="page">
        <Outlet />
      </main>
    </>
  )
}
