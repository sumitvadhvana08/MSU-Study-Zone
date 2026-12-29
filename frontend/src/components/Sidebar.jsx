import React, { useEffect } from 'react';
import { NavLink, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import {
  HomeIcon,
  BookIcon,
  FileIcon,
  CalendarIcon,
  CheckSquareIcon,
  UserIcon,
  UsersIcon,
  BuildingIcon,
  LayersIcon,
  FolderIcon,
  ListIcon,
  CloseIcon,
  LogoutIcon,
} from './Icons';

function NavLinks({ isAdmin, isStudent, onNavigate }) {
  const cls = ({ isActive }) => `sidebar-link${isActive ? ' active' : ''}`;

  return (
    <nav className="sidebar-nav" aria-label="Main navigation">
      {isStudent && (
        <>
          <NavLink to="/student/dashboard" className={cls} onClick={onNavigate}>
            <HomeIcon size={18} />
            <span>Home</span>
          </NavLink>
          <NavLink to="/student/materials" className={cls} onClick={onNavigate}>
            <FileIcon size={18} />
            <span>Library</span>
          </NavLink>
          <NavLink to="/student/timetable" className={cls} onClick={onNavigate}>
            <CalendarIcon size={18} />
            <span>Timetable</span>
          </NavLink>
          <NavLink to="/student/syllabus" className={cls} onClick={onNavigate}>
            <CheckSquareIcon size={18} />
            <span>Syllabus</span>
          </NavLink>
          <NavLink to="/student/profile" className={cls} onClick={onNavigate}>
            <UserIcon size={18} />
            <span>Profile</span>
          </NavLink>
        </>
      )}

      {isAdmin && (
        <>
          <NavLink to="/admin/dashboard" className={cls} onClick={onNavigate}>
            <HomeIcon size={18} />
            <span>Overview</span>
          </NavLink>
          <NavLink to="/admin/branches" className={cls} onClick={onNavigate}>
            <BuildingIcon size={18} />
            <span>Branches</span>
          </NavLink>
          <NavLink to="/admin/semesters" className={cls} onClick={onNavigate}>
            <LayersIcon size={18} />
            <span>Semesters</span>
          </NavLink>
          <NavLink to="/admin/subjects" className={cls} onClick={onNavigate}>
            <BookIcon size={18} />
            <span>Subjects</span>
          </NavLink>
          <NavLink to="/admin/materials" className={cls} onClick={onNavigate}>
            <FolderIcon size={18} />
            <span>Materials</span>
          </NavLink>
          <NavLink to="/admin/timetable" className={cls} onClick={onNavigate}>
            <CalendarIcon size={18} />
            <span>Timetable</span>
          </NavLink>
          <NavLink to="/admin/syllabus" className={cls} onClick={onNavigate}>
            <ListIcon size={18} />
            <span>Syllabus units</span>
          </NavLink>
          <NavLink to="/admin/students" className={cls} onClick={onNavigate}>
            <UsersIcon size={18} />
            <span>Students</span>
          </NavLink>
        </>
      )}
    </nav>
  );
}

export default function Sidebar({ mobileOpen = false, onClose }) {
  const { user, isAdmin, isStudent, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  // Close mobile drawer when route changes
  useEffect(() => {
    if (mobileOpen && onClose) {
      onClose();
    }
  }, [location.pathname]);

  // Close mobile drawer on Escape
  useEffect(() => {
    if (!mobileOpen) return undefined;
    function handleKey(e) {
      if (e.key === 'Escape' && onClose) onClose();
    }
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', handleKey);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener('keydown', handleKey);
    };
  }, [mobileOpen, onClose]);

  async function handleLogout() {
    if (onClose) onClose();
    await logout();
    navigate('/login');
  }

  return (
    <>
      <aside className="app-sidebar">
        <div className="sidebar-heading">
          {isAdmin ? 'Administration' : 'Study library'}
        </div>
        <NavLinks isAdmin={isAdmin} isStudent={isStudent} />
      </aside>

      {mobileOpen && (
        <div
          className="drawer-backdrop"
          onClick={(e) => {
            if (e.target === e.currentTarget && onClose) onClose();
          }}
        >
          <aside
            id="app-mobile-drawer"
            className="drawer-panel"
            role="dialog"
            aria-modal="true"
            aria-label="Navigation menu"
          >
            <div className="drawer-top">
              <span className="drawer-title">
                {isAdmin ? 'Administration' : 'Study library'}
              </span>
              <button
                type="button"
                className="icon-btn"
                onClick={onClose}
                aria-label="Close navigation menu"
              >
                <CloseIcon size={20} />
              </button>
            </div>

            {user && (
              <div className="drawer-account">
                <div className="drawer-account-name">{user.fullName}</div>
                <div className="drawer-account-meta">
                  {user.email}
                </div>
                <div className="drawer-account-meta">
                  {user.role === 'ADMIN'
                    ? 'Administrator'
                    : user.branchName && user.semesterNumber
                    ? `${user.branchName}, Sem ${user.semesterNumber}`
                    : 'Student'}
                </div>
              </div>
            )}

            <NavLinks isAdmin={isAdmin} isStudent={isStudent} onNavigate={onClose} />

            <div className="sidebar-footer sidebar-footer-drawer">
              <button
                type="button"
                onClick={handleLogout}
                className="btn btn-secondary btn-block"
              >
                <LogoutIcon size={16} />
                <span>Sign out</span>
              </button>
            </div>
          </aside>
        </div>
      )}
    </>
  );
}
