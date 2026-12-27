import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();

  async function handleLogout() {
    await logout();
    navigate('/login');
  }

  return (
    <header style={{
      background: '#0b3c5d',
      color: '#ffffff',
      padding: '12px 24px',
      borderBottom: '3px solid #d99b00',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      position: 'sticky',
      top: 0,
      zIndex: 100,
      boxShadow: '0 2px 8px rgba(0,0,0,0.1)'
    }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
        <Link to="/" style={{ display: 'flex', alignItems: 'center', gap: '10px', color: '#ffffff', textDecoration: 'none' }}>
          <div style={{
            background: '#d99b00',
            color: '#0b3c5d',
            width: '36px',
            height: '36px',
            borderRadius: '8px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontWeight: 800,
            fontSize: '1.2rem'
          }}>
            M
          </div>
          <div>
            <div style={{ fontWeight: 700, fontSize: '1.15rem', letterSpacing: '-0.02em' }}>MSUStudyZone</div>
            <div style={{ fontSize: '0.72rem', opacity: 0.8, letterSpacing: '0.04em' }}>THE MAHARAJA SAYAJIRAO UNIVERSITY OF BARODA</div>
          </div>
        </Link>
      </div>

      <div style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
        {isAuthenticated ? (
          <>
            <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
              {user.pictureUrl ? (
                <img
                  src={user.pictureUrl}
                  alt={user.fullName}
                  referrerPolicy="no-referrer"
                  style={{
                    width: '34px',
                    height: '34px',
                    borderRadius: '50%',
                    objectFit: 'cover',
                    border: '2px solid #d99b00'
                  }}
                />
              ) : null}
              <div style={{ textAlign: 'right' }}>
                <div style={{ fontWeight: 600, fontSize: '0.9rem' }}>{user.fullName}</div>
                <div style={{ fontSize: '0.75rem', opacity: 0.85, display: 'flex', alignItems: 'center', gap: '6px', justifyContent: 'flex-end' }}>
                  <span className={`badge ${user.role === 'ADMIN' ? 'badge-warning' : 'badge-primary'}`} style={{ fontSize: '0.65rem' }}>
                    {user.role}
                  </span>
                  {user.authProvider === 'GOOGLE' && (
                    <span style={{ fontSize: '0.65rem', background: 'rgba(255,255,255,0.2)', padding: '1px 5px', borderRadius: '4px' }}>
                      Google
                    </span>
                  )}
                  {user.role === 'STUDENT' && user.branchName && (
                    <span>
                      {user.branchName} · Sem {user.semesterNumber}
                    </span>
                  )}
                </div>
              </div>
            </div>
            <button
              onClick={handleLogout}
              className="btn btn-secondary btn-sm"
              style={{ background: 'rgba(255,255,255,0.15)', color: '#ffffff', border: '1px solid rgba(255,255,255,0.3)' }}
            >
              Sign Out
            </button>
          </>
        ) : (
          <div style={{ display: 'flex', gap: '10px' }}>
            <Link to="/login" className="btn btn-sm" style={{ color: '#ffffff', background: 'transparent', border: '1px solid rgba(255,255,255,0.4)' }}>
              Sign In
            </Link>
            <Link to="/register" className="btn btn-sm" style={{ background: '#d99b00', color: '#0b3c5d' }}>
              Register
            </Link>
          </div>
        )}
      </div>
    </header>
  );
}
