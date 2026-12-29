import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { request, downloadFile, viewFile } from '../../api/client';
import Alert from '../../components/Alert';
import { EyeIcon, DownloadIcon, UploadIcon } from '../../components/Icons';

function getFileTag(fileName) {
  const lower = (fileName || '').toLowerCase();
  if (lower.endsWith('.pdf')) return <span className="tag tag-pdf">PDF</span>;
  if (lower.endsWith('.pptx')) return <span className="tag tag-ppt">PPTX</span>;
  if (lower.endsWith('.ppt')) return <span className="tag tag-ppt">PPT</span>;
  return null;
}

export default function AdminDashboard() {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [downloadingId, setDownloadingId] = useState(null);
  const [viewingId, setViewingId] = useState(null);

  useEffect(() => {
    loadStats();
  }, []);

  async function loadStats() {
    try {
      setLoading(true);
      setError('');
      const res = await request('/api/admin/dashboard');
      if (res && res.data) {
        setStats(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load dashboard.');
    } finally {
      setLoading(false);
    }
  }

  async function handleDownload(material) {
    try {
      setDownloadingId(material.id);
      await downloadFile(`/api/admin/materials/${material.id}/download`, material.fileName);
    } catch (err) {
      setError(`Download failed: ${err.message}`);
    } finally {
      setDownloadingId(null);
    }
  }

  async function handleView(material) {
    try {
      setViewingId(material.id);
      await viewFile(`/api/admin/materials/${material.id}/view`);
    } catch (err) {
      setError(`Unable to open preview: ${err.message}`);
    } finally {
      setViewingId(null);
    }
  }

  if (loading) {
    return (
      <div className="state-box" role="status">
        Loading overview...
      </div>
    );
  }

  if (!stats) {
    return (
      <div>
        <Alert type="danger" message={error || 'Failed to load overview.'} onClose={() => setError('')} />
        <button type="button" onClick={loadStats} className="btn btn-secondary btn-sm">
          Try again
        </button>
      </div>
    );
  }

  const {
    totalStudents,
    totalBranches,
    totalSubjects,
    totalMaterials,
    totalTimetableEntries,
    totalSyllabusUnits,
    recentUploads,
    recentStudents,
  } = stats;

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Overview</h1>
          <p className="page-subtitle">Manage branches, subjects, materials, schedules, and student accounts.</p>
        </div>
        <Link to="/admin/materials" className="btn btn-primary btn-sm">
          <UploadIcon size={15} />
          <span>Upload material</span>
        </Link>
      </header>

      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="summary-strip summary-strip-6" aria-label="Library totals">
        <div className="summary-cell">
          <div className="summary-label">Students</div>
          <div className="summary-value">{totalStudents}</div>
        </div>
        <div className="summary-cell">
          <div className="summary-label">Branches</div>
          <div className="summary-value">{totalBranches}</div>
        </div>
        <div className="summary-cell">
          <div className="summary-label">Subjects</div>
          <div className="summary-value">{totalSubjects}</div>
        </div>
        <div className="summary-cell">
          <div className="summary-label">Materials</div>
          <div className="summary-value">{totalMaterials}</div>
        </div>
        <div className="summary-cell">
          <div className="summary-label">Lectures</div>
          <div className="summary-value">{totalTimetableEntries}</div>
        </div>
        <div className="summary-cell">
          <div className="summary-label">Syllabus units</div>
          <div className="summary-value">{totalSyllabusUnits}</div>
        </div>
      </div>

      <div className="split-grid">
        <section className="content-section" aria-labelledby="recent-uploads-heading">
          <div className="section-header">
            <h2 id="recent-uploads-heading" className="section-title">
              Recent uploads
            </h2>
            <Link to="/admin/materials" className="section-link">
              Manage all
            </Link>
          </div>

          {recentUploads.length === 0 ? (
            <div className="state-box">No study materials uploaded yet.</div>
          ) : (
            <ul className="row-list">
              {recentUploads.map((mat) => (
                <li key={mat.id} className="row-item">
                  <div className="row-main">
                    <div className="row-title">
                      {getFileTag(mat.fileName)}
                      <span>{mat.title}</span>
                    </div>
                    <div className="row-meta">
                      <span>{mat.subjectCode}</span>
                      <span>{mat.branchName}</span>
                      <span className="tabular">
                        {(mat.fileSize / (1024 * 1024)).toFixed(2)} MB
                      </span>
                    </div>
                  </div>
                  <div className="row-side">
                    <button
                      type="button"
                      onClick={() => handleView(mat)}
                      disabled={viewingId === mat.id}
                      className="btn btn-secondary btn-sm"
                    >
                      <EyeIcon size={15} />
                      <span>{viewingId === mat.id ? 'Opening' : 'View'}</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => handleDownload(mat)}
                      disabled={downloadingId === mat.id}
                      className="btn btn-secondary btn-sm"
                    >
                      <DownloadIcon size={15} />
                      <span>{downloadingId === mat.id ? 'Saving' : 'Download'}</span>
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="content-section" aria-labelledby="recent-students-heading">
          <div className="section-header">
            <h2 id="recent-students-heading" className="section-title">
              Recent students
            </h2>
            <Link to="/admin/students" className="section-link">
              Directory
            </Link>
          </div>

          {recentStudents.length === 0 ? (
            <div className="state-box">No registered students yet.</div>
          ) : (
            <ul className="row-list">
              {recentStudents.map((st) => (
                <li key={st.id} className="row-item">
                  <div className="row-main">
                    <div className="row-title">{st.fullName}</div>
                    <div className="row-meta">
                      <span>{st.email}</span>
                      {st.branchName && (
                        <span>
                          {st.branchName}
                          {st.semesterNumber ? `, Sem ${st.semesterNumber}` : ''}
                        </span>
                      )}
                    </div>
                  </div>
                  <div className="row-side">
                    <span className={`tag ${st.active ? 'tag-active' : 'tag-inactive'}`}>
                      {st.active ? 'Active' : 'Inactive'}
                    </span>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
    </div>
  );
}
