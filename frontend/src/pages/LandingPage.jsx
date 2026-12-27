import React from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';

export default function LandingPage() {
  const { isAuthenticated, user } = useAuth();

  const dashboardPath = user?.role === 'ADMIN' ? '/admin/dashboard' : '/student/dashboard';

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', background: '#f8fafc' }}>
      <Navbar />

      {/* Hero Section */}
      <section style={{
        background: 'linear-gradient(135deg, #0b3c5d 0%, #1d65a6 100%)',
        color: '#ffffff',
        padding: '80px 24px',
        textAlign: 'center'
      }}>
        <div style={{ maxWidth: '850px', margin: '0 auto' }}>
          <span style={{
            background: 'rgba(217, 155, 0, 0.25)',
            color: '#ffd166',
            padding: '6px 14px',
            borderRadius: '9999px',
            fontSize: '0.85rem',
            fontWeight: 700,
            textTransform: 'uppercase',
            letterSpacing: '0.08em',
            display: 'inline-block',
            marginBottom: '16px'
          }}>
            Faculty of Technology & Engineering
          </span>
          <h1 style={{ fontSize: '2.8rem', fontWeight: 800, color: '#ffffff', marginBottom: '18px', letterSpacing: '-0.02em' }}>
            MSU Study Zone
          </h1>
          <p style={{ fontSize: '1.25rem', opacity: 0.9, lineHeight: 1.6, marginBottom: '32px' }}>
            The centralized academic repository for Maharaja Sayajirao University students.
            Access lecture notes, verified study materials, real-time timetables, and track your syllabus progress.
          </p>

          <div style={{ display: 'flex', justifyContent: 'center', gap: '16px', flexWrap: 'wrap' }}>
            {isAuthenticated ? (
              <Link to={dashboardPath} className="btn" style={{ background: '#d99b00', color: '#0b3c5d', padding: '12px 28px', fontSize: '1.05rem' }}>
                Go to Dashboard →
              </Link>
            ) : (
              <>
                <Link to="/login" className="btn" style={{ background: '#d99b00', color: '#0b3c5d', padding: '12px 28px', fontSize: '1.05rem' }}>
                  Sign In to Account
                </Link>
                <Link to="/register" className="btn btn-secondary" style={{ padding: '12px 28px', fontSize: '1.05rem', background: 'rgba(255,255,255,0.1)', color: '#ffffff', borderColor: 'rgba(255,255,255,0.3)' }}>
                  Student Registration
                </Link>
              </>
            )}
          </div>
        </div>
      </section>

      {/* Feature Highlights */}
      <section style={{ maxWidth: '1200px', margin: '-40px auto 60px', padding: '0 24px', width: '100%' }}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '24px' }}>
          <div className="card" style={{ borderTop: '4px solid #0b3c5d' }}>
            <div style={{ fontSize: '2rem', marginBottom: '12px' }}>📚</div>
            <h3 className="card-title">Curriculum PDFs</h3>
            <p style={{ color: '#64748b', fontSize: '0.92rem' }}>
              Download official course lecture notes and reference materials verified and organized strictly by branch, semester, and course.
            </p>
          </div>

          <div className="card" style={{ borderTop: '4px solid #1d65a6' }}>
            <div style={{ fontSize: '2rem', marginBottom: '12px' }}>🗓️</div>
            <h3 className="card-title">Live Timetable</h3>
            <p style={{ color: '#64748b', fontSize: '0.92rem' }}>
              Check daily lecture schedules, classroom assignments, lecture hours, and faculty designations anytime on mobile or desktop.
            </p>
          </div>

          <div className="card" style={{ borderTop: '4px solid #d99b00' }}>
            <div style={{ fontSize: '2rem', marginBottom: '12px' }}>📂</div>
            <h3 className="card-title">3-Tier Study Materials</h3>
            <p style={{ color: '#64748b', fontSize: '0.92rem' }}>
              Access organized materials divided into Faculty Material, Senior Handwritten Notes, and Previous Year Papers (PYQs).
            </p>
          </div>
        </div>
      </section>

      {/* Footer */}
      <footer style={{ marginTop: 'auto', background: '#0b3c5d', color: '#cbd5e1', padding: '24px', textAlign: 'center', fontSize: '0.88rem' }}>
        <p>© {new Date().getFullYear()} MSUStudyZone — The Maharaja Sayajirao University of Baroda, Vadodara, Gujarat, India.</p>
        <p style={{ opacity: 0.7, fontSize: '0.78rem', marginTop: '4px' }}>Strictly for student and educational use.</p>
      </footer>
    </div>
  );
}
