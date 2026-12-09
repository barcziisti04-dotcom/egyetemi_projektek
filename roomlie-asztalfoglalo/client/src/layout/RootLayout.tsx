import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAppSelector, useAppDispatch } from '../store/hooks';
import { clearCredentials } from '../store/authSlice';
import { apiLogout } from '../api/auth';
import { useTheme } from '../hooks/useTheme';

function getInitials(name: string): string {
  return name
    .split(' ')
    .map(w => w[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
}

export default function RootLayout() {
  const { user, token } = useAppSelector(state => state.auth);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  const role = user?.role ?? 'visitor';
  const { dark, toggle } = useTheme();

  const handleLogout = async () => {
    if (token) {
      try { await apiLogout(token); } catch { }
    }
    dispatch(clearCredentials());
    navigate('/login');
  };

  return (
    <div className="app-shell">
      <header className="header">
        <div className="header-left">
          <NavLink to="/" className="logo-link">
            <span className="logo-icon">R</span>
            <span className="logo">Roomlie</span>
          </NavLink>
          <div className="header-divider" />
          <nav className="nav-links">
            <NavLink
              to="/"
              end
              className={({ isActive }) => `nav-link${isActive ? ' nav-link-active' : ''}`}
            >
              Terem
            </NavLink>
            {role === 'user' && (
              <NavLink
                to="/bookings"
                className={({ isActive }) => `nav-link${isActive ? ' nav-link-active' : ''}`}
              >
                Foglalásaim
              </NavLink>
            )}
            {role === 'admin' && (
              <>
                <NavLink
                  to="/admin/add-table"
                  className={({ isActive }) => `nav-link${isActive ? ' nav-link-active' : ''}`}
                >
                  Asztal hozzáadása
                </NavLink>
                <NavLink
                  to="/admin/bookings"
                  className={({ isActive }) => `nav-link${isActive ? ' nav-link-active' : ''}`}
                >
                  Beérkezett foglalások
                </NavLink>
              </>
            )}
          </nav>
        </div>

        <div className="header-right">
          <button className="btn btn-sm btn-ghost theme-toggle" onClick={toggle} aria-label="Téma váltás">
            {dark ? '☀' : '☾'}
          </button>
          {user ? (
            <>
              <div className="user-avatar">{getInitials(user.name)}</div>
              <span className="user-name">
                {user.name}
                {role === 'admin' && <span className="role-badge">Admin</span>}
              </span>
              <button className="btn btn-sm btn-ghost" onClick={handleLogout}>
                Kijelentkezés
              </button>
            </>
          ) : (
            <>
              <NavLink
                to="/login"
                className={({ isActive }) => `nav-link${isActive ? ' nav-link-active' : ''}`}
              >
                Bejelentkezés
              </NavLink>
              <NavLink to="/register" className="btn btn-sm btn-outline">
                Regisztráció
              </NavLink>
            </>
          )}
        </div>
      </header>

      <Outlet />
    </div>
  );
}
