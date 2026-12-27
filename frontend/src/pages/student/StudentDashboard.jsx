import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { request, downloadFile, viewFile } from '../../api/client';
import Alert from '../../components/Alert';

export default function StudentDashboard() {
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [downloadingId, setDownloadingId] = useState(null);
  const [viewingId, setViewingId] = useState(null);

  useEffect(() => {
    loadDashboard();
  }, []);

  async function loadDashboard() {
    try {
      setLoading(true);
      const res = await request('/api/student/dashboard');
      if (res && res.data) {
        setDashboard(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load student dashboard');
    } finally {
      setLoading(false);
    }
  }

  async function handleDownload(material) {
    try {
      setDownloadingId(material.id);
      await downloadFile(`/api/student/materials/${material.id}/download`, material.fileName);
    } catch (err) {
      alert(`Download failed: ${err.message}`);
    } finally {
      setDownloadingId(null);
    }
  }

  async function handleView(material) {
    try {
      setViewingId(material.id);
      await viewFile(`/api/student/materials/${material.id}/view`);
    } catch (err) {
      alert(`Unable to open preview: ${err.message}`);
    } finally {
      setViewingId(null);
    }
  }

  if (loading) {
    return <div style={{ padding: '30px', textAlign: 'center', color: '#64748b' }}>Loading dashboard...</div>;
  }

  if (!dashboard) {
    return <Alert type="danger" message={error || 'No dashboard data available'} />;
  }

  const { profile, enrolledSubjects, recentMaterials, upcomingTimetable, totalUnits, completedUnits, overallCompletionPercentage } = dashboard;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Welcome back, {profile.fullName}!</h1>
          <p className="page-subtitle">
            {profile.branchName} · Semester {profile.semesterNumber} · {profile.email}
          </p>
        </div>
        <Link to="/student/materials" className="btn btn-primary btn-sm">
          Browse Study Materials →
        </Link>
      </div>

      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Metrics Row */}
      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Study Materials</div>
            <div className="stat-value">{recentMaterials.length > 0 ? `${recentMaterials.length}+` : '0'}</div>
            <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '2px' }}>
              Materials for your semester
            </div>
          </div>
          <div className="stat-icon" style={{ background: '#e0f2fe', color: '#0369a1' }}>📚</div>
        </div>

        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Enrolled Subjects</div>
            <div className="stat-value">{enrolledSubjects.length}</div>
            <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '2px' }}>Active this semester</div>
          </div>
          <div className="stat-icon">📖</div>
        </div>

        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Upcoming Lectures</div>
            <div className="stat-value">{upcomingTimetable.length}</div>
            <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '2px' }}>On today's schedule</div>
          </div>
          <div className="stat-icon" style={{ background: '#fffbeb', color: '#d99b00' }}>⏰</div>
        </div>
      </div>

      {/* Two Column Layout: Upcoming Lectures & Recent Study Materials */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(350px, 1fr))', gap: '24px', marginBottom: '28px' }}>
        
        {/* Today's Lectures */}
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
            <h2 className="card-title" style={{ margin: 0 }}>🗓️ Lecture Timetable</h2>
            <Link to="/student/timetable" style={{ fontSize: '0.85rem', fontWeight: 600 }}>
              Full Week →
            </Link>
          </div>

          {upcomingTimetable.length === 0 ? (
            <p style={{ color: '#94a3b8', fontSize: '0.9rem' }}>No lectures scheduled for today.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              {upcomingTimetable.map((lec) => (
                <div
                  key={lec.id}
                  style={{
                    padding: '12px 14px',
                    borderRadius: '8px',
                    background: '#f8fafc',
                    border: '1px solid #e2e8f0',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between'
                  }}
                >
                  <div>
                    <div style={{ fontWeight: 600, fontSize: '0.95rem', color: '#0b3c5d' }}>
                      {lec.subjectName} ({lec.subjectCode})
                    </div>
                    <div style={{ fontSize: '0.82rem', color: '#64748b', marginTop: '2px' }}>
                      📍 {lec.classroom} {lec.facultyName && `· Faculty: ${lec.facultyName}`}
                    </div>
                  </div>
                  <div style={{ textAlign: 'right' }}>
                    <span className="badge badge-primary">
                      {lec.startTime.substring(0, 5)} - {lec.endTime.substring(0, 5)}
                    </span>
                    <div style={{ fontSize: '0.75rem', color: '#94a3b8', marginTop: '2px' }}>{lec.dayOfWeek}</div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Study Materials */}
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
            <h2 className="card-title" style={{ margin: 0 }}>📚 Recent Study Materials</h2>
            <Link to="/student/materials" style={{ fontSize: '0.85rem', fontWeight: 600 }}>
              View All →
            </Link>
          </div>

          {recentMaterials.length === 0 ? (
            <p style={{ color: '#94a3b8', fontSize: '0.9rem' }}>No study materials uploaded yet for this semester.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              {recentMaterials.map((mat) => (
                <div
                  key={mat.id}
                  style={{
                    padding: '12px 14px',
                    borderRadius: '8px',
                    background: '#f8fafc',
                    border: '1px solid #e2e8f0',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between'
                  }}
                >
                  <div>
                    <div style={{ fontWeight: 600, fontSize: '0.95rem', color: '#0b3c5d' }}>{mat.title}</div>
                    <div style={{ fontSize: '0.82rem', color: '#64748b', marginTop: '2px' }}>
                      {mat.subjectCode} · {(mat.fileSize / (1024 * 1024)).toFixed(2)} MB
                    </div>
                  </div>
                  <div style={{ display: 'flex', gap: '8px' }}>
                    <button
                      type="button"
                      onClick={() => handleView(mat)}
                      disabled={viewingId === mat.id}
                      className="btn-action-view btn-sm"
                      title="Open or preview in new tab"
                    >
                      {viewingId === mat.id ? '...' : '👁️ View'}
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDownload(mat)}
                      disabled={downloadingId === mat.id}
                      className="btn-action-download btn-sm"
                      title="Download document"
                    >
                      {downloadingId === mat.id ? '...' : '⬇️ Download'}
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* Enrolled Subjects Summary */}
      <div className="card">
        <h2 className="card-title">📖 Enrolled Subjects ({enrolledSubjects.length})</h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: '16px', marginTop: '14px' }}>
          {enrolledSubjects.map((sub) => (
            <div
              key={sub.id}
              style={{
                padding: '16px',
                borderRadius: '8px',
                border: '1px solid #e2e8f0',
                background: '#ffffff'
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span className="badge badge-primary">{sub.code}</span>
                <span style={{ fontSize: '0.8rem', color: '#64748b' }}>Sem {sub.semesterNumber}</span>
              </div>
              <div style={{ fontWeight: 600, fontSize: '1rem', marginTop: '8px', color: '#0f172a' }}>
                {sub.name}
              </div>
              <div style={{ marginTop: '12px', display: 'flex', gap: '8px' }}>
                <Link to={`/student/materials?subjectId=${sub.id}`} className="btn btn-secondary btn-sm" style={{ flex: 1 }}>
                  Materials
                </Link>
                <Link to="/student/syllabus" className="btn btn-primary btn-sm" style={{ flex: 1 }}>
                  Syllabus
                </Link>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
