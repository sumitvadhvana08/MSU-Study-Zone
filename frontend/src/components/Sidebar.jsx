import React from 'react';
import { NavLink } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Sidebar() {
  const { user, isAdmin, isStudent } = useAuth();

  const linkStyle = ({ isActive }) => ({
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
    padding: '10px 16px',
    borderRadius: '8px',
    fontSize: '0.92rem',
    fontWeight: 500,
    textDecoration: 'none',
    color: isActive ? '#0b3c5d' : '#475569',
    background: isActive ? '#e8f0fe' : 'transparent',
    borderLeft: isActive ? '4px solid #0b3c5d' : '4px solid transparent',
    transition: 'all 0.15s ease',
  });

  return (
    <aside style={{
      width: '260px',
      background: '#ffffff',
      borderRight: '1px solid #e2e8f0',
      padding: '24px 16px',
      display: 'flex',
      flexDirection: 'column',
      gap: '6px',
    }}>
      <div style={{ fontSize: '0.75rem', fontWeight: 700, color: '#94a3b8', textTransform: 'uppercase', letterSpacing: '0.08em', marginBottom: '8px', paddingLeft: '8px' }}>
        {isAdmin ? 'Administration Portal' : 'Student Academic Hub'}
      </div>

      {isStudent && (
        <>
          <NavLink to="/student/dashboard" style={linkStyle}>
            📊 Dashboard
          </NavLink>
          <NavLink to="/student/materials" style={linkStyle}>
            📚 Study Materials
          </NavLink>
          <NavLink to="/student/timetable" style={linkStyle}>
            🗓️ Timetable Schedule
          </NavLink>
          <NavLink to="/student/profile" style={linkStyle}>
            👤 My Profile
          </NavLink>
        </>
      )}

      {isAdmin && (
        <>
          <NavLink to="/admin/dashboard" style={linkStyle}>
            📊 Dashboard Overview
          </NavLink>
          <NavLink to="/admin/branches" style={linkStyle}>
            🏛️ Branches
          </NavLink>
          <NavLink to="/admin/semesters" style={linkStyle}>
            🔢 Semesters
          </NavLink>
          <NavLink to="/admin/subjects" style={linkStyle}>
            📖 Subjects
          </NavLink>
          <NavLink to="/admin/materials" style={linkStyle}>
            📁 Study Materials
          </NavLink>
          <NavLink to="/admin/timetable" style={linkStyle}>
            ⏰ Timetable Schedule
          </NavLink>
          <NavLink to="/admin/syllabus" style={linkStyle}>
            📝 Syllabus Units
          </NavLink>
          <NavLink to="/admin/students" style={linkStyle}>
            👥 Student Directory
          </NavLink>
        </>
      )}
    </aside>
  );
}
