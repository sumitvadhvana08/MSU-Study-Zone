import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { request, downloadFile } from '../../api/client';
import Alert from '../../components/Alert';

export default function AdminDashboard() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [downloadingId, setDownloadingId] = useState(null);

  useEffect(() => {
    loadStats();
  }, []);

  async function loadStats() {
    try {
      setLoading(true);
      const res = await request('/api/admin/dashboard');
      if (res && res.data) {
        setStats(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load administrator dashboard');
    } finally {
      setLoading(false);
    }
  }

  async function handleDownload(material) {
    try {
      setDownloadingId(material.id);
      await downloadFile(`/api/admin/materials/${material.id}/download`, material.fileName);
    } catch (err) {
      alert(`Download failed: ${err.message}`);
    } finally {
      setDownloadingId(null);
    }
  }

  if (loading) {
    return <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading administrative metrics...</div>;
  }

  if (!stats) {
    return <Alert type="danger" message={error || 'Failed to retrieve stats'} />;
  }

  const { totalStudents, totalBranches, totalSubjects, totalMaterials, totalTimetableEntries, totalSyllabusUnits, recentUploads, recentStudents } = stats;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">⚙️ Administrator Control Panel</h1>
          <p className="page-subtitle">Centralized governance for MSU curriculum, departments, schedules, and students</p>
        </div>
        <Link to="/admin/materials" className="btn btn-primary btn-sm">
          + Upload Study Material
        </Link>
      </div>

      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* 6 Metric Counters */}
      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Students</div>
            <div className="stat-value">{totalStudents}</div>
          </div>
          <div className="stat-icon">👥</div>
        </div>

        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Branches</div>
            <div className="stat-value">{totalBranches}</div>
          </div>
          <div className="stat-icon">🏛️</div>
        </div>

        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Subjects</div>
            <div className="stat-value">{totalSubjects}</div>
          </div>
          <div className="stat-icon">📖</div>
        </div>

        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Study Materials</div>
            <div className="stat-value">{totalMaterials}</div>
          </div>
          <div className="stat-icon">📁</div>
        </div>

        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Lectures Scheduled</div>
            <div className="stat-value">{totalTimetableEntries}</div>
          </div>
          <div className="stat-icon">⏰</div>
        </div>

        <div className="stat-card">
          <div className="stat-info">
            <div className="stat-label">Syllabus Units</div>
            <div className="stat-value">{totalSyllabusUnits}</div>
          </div>
          <div className="stat-icon">🎯</div>
        </div>
      </div>

      {/* Live Activity Feeds */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(400px, 1fr))', gap: '24px' }}>
        
        {/* Recent PDF Uploads */}
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
            <h2 className="card-title" style={{ margin: 0 }}>Recent Study Materials</h2>
            <Link to="/admin/materials" style={{ fontSize: '0.85rem', fontWeight: 600 }}>
              Manage All →
            </Link>
          </div>

          {recentUploads.length === 0 ? (
            <p style={{ color: '#94a3b8', fontSize: '0.9rem' }}>No study materials uploaded yet.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
              {recentUploads.map((mat) => (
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
                    <div style={{ fontWeight: 600, fontSize: '0.92rem', color: '#0b3c5d' }}>{mat.title}</div>
                    <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '2px' }}>
                      {mat.subjectCode} · {mat.branchName} · {(mat.fileSize / (1024 * 1024)).toFixed(2)} MB
                    </div>
                  </div>
                  <button
                    onClick={() => handleDownload(mat)}
                    disabled={downloadingId === mat.id}
                    className="btn btn-secondary btn-sm"
                  >
                    {downloadingId === mat.id ? 'Downloading...' : '⬇️ Download'}
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recently Registered Students */}
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
            <h2 className="card-title" style={{ margin: 0 }}>Recently Registered Students</h2>
            <Link to="/admin/students" style={{ fontSize: '0.85rem', fontWeight: 600 }}>
              View Directory →
            </Link>
          </div>

          {recentStudents.length === 0 ? (
            <p style={{ color: '#94a3b8', fontSize: '0.9rem' }}>No registered students found.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
              {recentStudents.map((st) => (
                <div
                  key={st.id}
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
                    <div style={{ fontWeight: 600, fontSize: '0.92rem', color: '#0f172a' }}>{st.fullName}</div>
                    <div style={{ fontSize: '0.8rem', color: '#64748b' }}>
                      {st.email} · {st.branchName || 'No Branch'} {st.semesterNumber && `(Sem ${st.semesterNumber})`}
                    </div>
                  </div>
                  <span className={`badge ${st.active ? 'badge-success' : 'badge-danger'}`}>
                    {st.active ? 'Active' : 'Inactive'}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
