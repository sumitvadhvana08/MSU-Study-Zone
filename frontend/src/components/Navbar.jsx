import React, { useState, useEffect } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import { BrandMark, MenuIcon, CloseIcon, LogoutIcon, SunIcon, MoonIcon } from './Icons';

export default function Navbar({ onMenuToggle, menuOpen = false, showMenuButton = false }) {
  const { user, isAuthenticated, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();
  const location = useLocation();
  const [publicMenuOpen, setPublicMenuOpen] = useState(false);

  const isPublic = !showMenuButton;
  const dashboardPath = user?.role === 'ADMIN' ? '/admin/dashboard' : '/student/dashboard';

  useEffect(() => {
    if (publicMenuOpen) {
      setPublicMenuOpen(false);
    }
  }, [location.pathname, location.hash]);

  useEffect(() => {
    if (!publicMenuOpen) return undefined;
    function handleKey(e) {
      if (e.key === 'Escape') setPublicMenuOpen(false);
    }
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', handleKey);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener('keydown', handleKey);
    };
  }, [publicMenuOpen]);

  async function handleLogout() {
    setPublicMenuOpen(false);
    await logout();
    navigate('/login');
  }

  return (
    <>
      <header className="app-navbar">
        <div className="navbar-inner">
          <div className="navbar-left">
            {showMenuButton ? (
              <button
                type="button"
                className="menu-toggle-btn"
                onClick={onMenuToggle}
                aria-label="Open navigation menu"
                aria-expanded={menuOpen}
                aria-controls="app-mobile-drawer"
              >
                <MenuIcon size={22} />
              </button>
            ) : (
              <button
                type="button"
                className="menu-toggle-btn"
                onClick={() => setPublicMenuOpen((open) => !open)}
                aria-label="Open navigation menu"
                aria-expanded={publicMenuOpen}
                aria-controls="public-mobile-drawer"
              >
                <MenuIcon size={22} />
              </button>
            )}

            <Link to="/" className="brand-link">
              <span className="brand-mark-wrap">
                <BrandMark size={21} />
              </span>
              <span className="brand-text">
                <span className="brand-name">MSU Study Zone</span>
                {!isPublic && (
                  <span className="brand-sub">Faculty of Technology &amp; Engineering, Baroda</span>
                )}
              </span>
            </Link>
          </div>

          {isPublic && (
            <nav className="navbar-desktop-links" aria-label="Primary navigation">
              <NavLink
                to="/"
                end
                className={({ isActive }) => `navbar-nav-link${isActive ? ' active' : ''}`}
              >
                Home
              </NavLink>
              <NavLink
                to="/about"
                className={({ isActive }) => `navbar-nav-link${isActive ? ' active' : ''}`}
              >
                About
              </NavLink>
              <NavLink
                to="/contact"
                className={({ isActive }) => `navbar-nav-link${isActive ? ' active' : ''}`}
              >
                Contact
              </NavLink>
            </nav>
          )}

          <div className="navbar-right">
            <button
              type="button"
              onClick={toggleTheme}
              className="theme-toggle-btn"
              aria-label={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
              title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
            >
              {theme === 'dark' ? <SunIcon size={18} /> : <MoonIcon size={18} />}
            </button>

            {isPublic ? (
              <div className="navbar-public-actions">
                {isAuthenticated ? (
                  <>
                    <Link to={dashboardPath} className="navbar-btn">
                      Dashboard
                    </Link>
                    <button type="button" onClick={handleLogout} className="navbar-btn">
                      <LogoutIcon size={15} />
                      <span>Sign out</span>
                    </button>
                  </>
                ) : (
                  <>
                    <Link to="/login" className="navbar-btn">
                      Sign In
                    </Link>
                    <Link to="/register" className="navbar-btn navbar-btn-solid">
                      Register
                    </Link>
                  </>
                )}
              </div>
            ) : (
              isAuthenticated && (
                <>
                  <div className="navbar-user">
                    {user.pictureUrl && (
                      <img
                        src={user.pictureUrl}
                        alt=""
                        referrerPolicy="no-referrer"
                        className="navbar-avatar"
                      />
                    )}
                    <div>
                      <div className="navbar-user-name">{user.fullName}</div>
                      <div className="navbar-user-meta">
                        {user.role === 'ADMIN'
                          ? 'Administrator'
                          : user.branchName && user.semesterNumber
                          ? `${user.branchName}, Sem ${user.semesterNumber}`
                          : 'Student'}
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="navbar-btn navbar-signout-desktop"
                  >
                    <LogoutIcon size={15} />
                    <span>Sign out</span>
                  </button>
                </>
              )
            )}
          </div>
        </div>
      </header>

      {isPublic && publicMenuOpen && (
        <div
          className="drawer-backdrop"
          onClick={(e) => {
            if (e.target === e.currentTarget) setPublicMenuOpen(false);
          }}
        >
          <aside
            id="public-mobile-drawer"
            className="drawer-panel"
            role="dialog"
            aria-modal="true"
            aria-label="Site navigation"
          >
            <div className="drawer-top">
              <span className="drawer-title">MSU Study Zone</span>
              <button
                type="button"
                className="icon-btn"
                onClick={() => setPublicMenuOpen(false)}
                aria-label="Close navigation menu"
              >
                <CloseIcon size={20} />
              </button>
            </div>

            <nav className="sidebar-nav" aria-label="Mobile navigation">
              <NavLink
                to="/"
                end
                className={({ isActive }) => `sidebar-link${isActive ? ' active' : ''}`}
                onClick={() => setPublicMenuOpen(false)}
              >
                Home
              </NavLink>
              <NavLink
                to="/about"
                className={({ isActive }) => `sidebar-link${isActive ? ' active' : ''}`}
                onClick={() => setPublicMenuOpen(false)}
              >
                About
              </NavLink>
              <NavLink
                to="/contact"
                className={({ isActive }) => `sidebar-link${isActive ? ' active' : ''}`}
                onClick={() => setPublicMenuOpen(false)}
              >
                Contact
              </NavLink>
            </nav>

            <div className="drawer-actions">
              {isAuthenticated ? (
                <>
                  <Link
                    to={dashboardPath}
                    className="btn btn-primary btn-block"
                    onClick={() => setPublicMenuOpen(false)}
                  >
                    Open Dashboard
                  </Link>
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="btn btn-secondary btn-block"
                  >
                    <LogoutIcon size={16} />
                    <span>Sign out</span>
                  </button>
                </>
              ) : (
                <>
                  <Link
                    to="/login"
                    className="btn btn-secondary btn-block"
                    onClick={() => setPublicMenuOpen(false)}
                  >
                    Sign In
                  </Link>
                  <Link
                    to="/register"
                    className="btn btn-primary btn-block"
                    onClick={() => setPublicMenuOpen(false)}
                  >
                    Register
                  </Link>
                </>
              )}
            </div>
          </aside>
        </div>
      )}
    </>
  );
}
