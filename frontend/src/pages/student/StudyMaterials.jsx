import React, { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import { request, downloadFile, viewFile } from '../../api/client';
import Alert from '../../components/Alert';

const CATEGORIES = [
  { id: 'ALL', label: 'All Resources', icon: '📂' },
  { id: 'FACULTY_MATERIAL', label: 'Faculty Material', icon: '🎓' },
  { id: 'SENIOR_NOTES', label: 'Senior HandWritten Notes', icon: '✍️' },
  { id: 'PREVIOUS_YEAR_PAPERS', label: 'Previous Year Papers', icon: '📝' },
];

export default function StudyMaterials() {
  const [searchParams] = useSearchParams();
  const initialSubjectId = searchParams.get('subjectId') || '';

  const [materials, setMaterials] = useState([]);
  const [subjects, setSubjects] = useState([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState(initialSubjectId);
  const [activeCategory, setActiveCategory] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [downloadingId, setDownloadingId] = useState(null);
  const [viewingId, setViewingId] = useState(null);

  useEffect(() => {
    loadSubjects();
  }, []);

  useEffect(() => {
    loadMaterials();
  }, [selectedSubjectId, searchQuery, activeCategory]);

  async function loadSubjects() {
    try {
      const res = await request('/api/student/dashboard');
      if (res && res.data && res.data.enrolledSubjects) {
        setSubjects(res.data.enrolledSubjects);
      }
    } catch (err) {
      console.error('Failed to load subjects', err);
    }
  }

  async function loadMaterials() {
    try {
      setLoading(true);
      let url = '/api/student/materials?';
      if (selectedSubjectId) url += `subjectId=${selectedSubjectId}&`;
      if (searchQuery) url += `search=${encodeURIComponent(searchQuery)}&`;
      if (activeCategory && activeCategory !== 'ALL') url += `materialType=${activeCategory}&`;

      const res = await request(url);
      if (res && res.data) {
        setMaterials(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load study materials');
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

  function getFormatBadge(fileName) {
    if (!fileName) return null;
    const lower = fileName.toLowerCase();
    if (lower.endsWith('.pdf')) {
      return (
        <span style={{
          backgroundColor: '#ef4444',
          color: '#ffffff',
          fontSize: '0.68rem',
          fontWeight: 800,
          padding: '2px 7px',
          borderRadius: '4px',
          letterSpacing: '0.04em',
        }}>
          PDF
        </span>
      );
    }
    if (lower.endsWith('.pptx') || lower.endsWith('.ppt')) {
      return (
        <span style={{
          backgroundColor: '#ea580c',
          color: '#ffffff',
          fontSize: '0.68rem',
          fontWeight: 800,
          padding: '2px 7px',
          borderRadius: '4px',
          letterSpacing: '0.04em',
        }}>
          PPT
        </span>
      );
    }
    return null;
  }

  function getCategoryBadge(type) {
    switch (type) {
      case 'SENIOR_NOTES':
        return (
          <span style={{
            background: '#f3e8ff',
            color: '#7e22ce',
            fontSize: '0.72rem',
            fontWeight: 700,
            padding: '3px 8px',
            borderRadius: '6px',
            display: 'inline-flex',
            alignItems: 'center',
            gap: '4px'
          }}>
            ✍️ Senior Notes
          </span>
        );
      case 'PREVIOUS_YEAR_PAPERS':
        return (
          <span style={{
            background: '#fef3c7',
            color: '#b45309',
            fontSize: '0.72rem',
            fontWeight: 700,
            padding: '3px 8px',
            borderRadius: '6px',
            display: 'inline-flex',
            alignItems: 'center',
            gap: '4px'
          }}>
            📝 PYQ Paper
          </span>
        );
      case 'FACULTY_MATERIAL':
      default:
        return (
          <span style={{
            background: '#e0f2fe',
            color: '#0369a1',
            fontSize: '0.72rem',
            fontWeight: 700,
            padding: '3px 8px',
            borderRadius: '6px',
            display: 'inline-flex',
            alignItems: 'center',
            gap: '4px'
          }}>
            🎓 Faculty Material
          </span>
        );
    }
  }

  // Count by category for tab badges
  const categoryCounts = materials.reduce((acc, m) => {
    const cat = m.materialType || 'FACULTY_MATERIAL';
    acc[cat] = (acc[cat] || 0) + 1;
    return acc;
  }, {});

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">📚 Study Materials Hub</h1>
          <p className="page-subtitle">
            Curriculum resources organized into Faculty Material, Senior Handwritten Notes, and Previous Year Papers
          </p>
        </div>
      </div>

      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* 3-Part Category Tabs */}
      <div className="material-tabs-container">
        {CATEGORIES.map((cat) => {
          const isActive = activeCategory === cat.id;
          return (
            <button
              key={cat.id}
              type="button"
              className={`material-tab-btn ${isActive ? 'active' : ''}`}
              onClick={() => setActiveCategory(cat.id)}
            >
              <span>{cat.icon}</span>
              <span>{cat.label}</span>
              {cat.id !== 'ALL' && categoryCounts[cat.id] ? (
                <span
                  className="tab-counter"
                  style={{
                    background: isActive ? 'var(--primary)' : '#e2e8f0',
                    color: isActive ? '#ffffff' : '#64748b'
                  }}
                >
                  {categoryCounts[cat.id]}
                </span>
              ) : null}
            </button>
          );
        })}
      </div>

      {/* Filter and Search Bar */}
      <div className="card" style={{ marginBottom: '24px', padding: '16px 20px' }}>
        <div className="form-row">
          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Filter by Subject</label>
            <select
              className="form-control"
              value={selectedSubjectId}
              onChange={(e) => setSelectedSubjectId(e.target.value)}
            >
              <option value="">All Enrolled Subjects</option>
              {subjects.map((sub) => (
                <option key={sub.id} value={sub.id}>
                  {sub.code} - {sub.name}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Search Title, Notes, or Keywords</label>
            <input
              type="text"
              className="form-control"
              placeholder="e.g. Unit 1, Trees, Mid-sem 2024..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
          </div>
        </div>
      </div>

      {/* Materials List */}
      {loading ? (
        <div style={{ textAlign: 'center', padding: '50px', color: '#64748b' }}>
          <div style={{ fontSize: '1.5rem', marginBottom: '8px' }}>⏳</div>
          Loading resources...
        </div>
      ) : materials.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: '50px 24px', color: '#64748b' }}>
          <div style={{ fontSize: '2.8rem', marginBottom: '12px' }}>📂</div>
          <h3 style={{ color: '#0b3c5d', marginBottom: '6px' }}>No Study Materials Found</h3>
          <p style={{ fontSize: '0.92rem', maxWidth: '480px', margin: '0 auto' }}>
            {selectedSubjectId || searchQuery || activeCategory !== 'ALL'
              ? 'No matching files found for the selected category or search filter.'
              : 'No study materials have been uploaded for your branch and semester yet.'}
          </p>
        </div>
      ) : (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(330px, 1fr))', gap: '22px' }}>
          {materials.map((mat) => (
            <div key={mat.id} className="material-card-modern">
              <div>
                {/* Header: Subject & Category Badge */}
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
                  {getCategoryBadge(mat.materialType)}
                  <span className="badge badge-primary">{mat.subjectCode}</span>
                </div>

                {/* Title */}
                <h3 style={{ fontSize: '1.08rem', fontWeight: 700, color: '#0b3c5d', marginBottom: '8px', lineHeight: 1.35 }}>
                  {mat.title}
                </h3>

                {/* Description */}
                <p style={{ fontSize: '0.86rem', color: '#64748b', marginBottom: '14px', lineHeight: 1.45 }}>
                  {mat.description || 'No specific description provided.'}
                </p>

                {/* Metadata Pill */}
                <div style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '8px',
                  padding: '8px 12px',
                  background: '#f8fafc',
                  borderRadius: '8px',
                  marginBottom: '16px',
                  border: '1px solid #f1f5f9'
                }}>
                  {getFormatBadge(mat.fileName)}
                  <span style={{ fontSize: '0.78rem', color: '#475569', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', flex: 1 }}>
                    {mat.fileName}
                  </span>
                  <span style={{ fontSize: '0.74rem', color: '#94a3b8', fontWeight: 600 }}>
                    {(mat.fileSize / (1024 * 1024)).toFixed(2)} MB
                  </span>
                </div>
              </div>

              {/* Action Buttons Section */}
              <div style={{ borderTop: '1px solid #f1f5f9', paddingTop: '14px' }}>
                <div style={{ fontSize: '0.74rem', color: '#94a3b8', marginBottom: '12px' }}>
                  Uploaded by {mat.uploaderName} · {mat.uploadedAt ? new Date(mat.uploadedAt).toLocaleDateString() : ''}
                </div>

                {/* Redesigned View & Download Action Buttons */}
                <div style={{ display: 'flex', gap: '10px' }}>
                  <button
                    type="button"
                    onClick={() => handleView(mat)}
                    disabled={viewingId === mat.id}
                    className="btn-action-view"
                    title="Open document preview in a new tab"
                  >
                    {viewingId === mat.id ? (
                      'Loading...'
                    ) : (
                      <>
                        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
                          <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path>
                          <circle cx="12" cy="12" r="3"></circle>
                        </svg>
                        <span>View Online</span>
                      </>
                    )}
                  </button>

                  <button
                    type="button"
                    onClick={() => handleDownload(mat)}
                    disabled={downloadingId === mat.id}
                    className="btn-action-download"
                    title="Download document directly to your device"
                  >
                    {downloadingId === mat.id ? (
                      'Downloading...'
                    ) : (
                      <>
                        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
                          <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path>
                          <polyline points="7 10 12 15 17 10"></polyline>
                          <line x1="12" y1="15" x2="12" y2="3"></line>
                        </svg>
                        <span>Download</span>
                      </>
                    )}
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
