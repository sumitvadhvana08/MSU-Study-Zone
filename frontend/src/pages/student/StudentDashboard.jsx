import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { request, downloadFile, viewFile } from '../../api/client';
import Alert from '../../components/Alert';
import { EyeIcon, DownloadIcon } from '../../components/Icons';

function formatLabel(day) {
  if (!day) return '';
  return day.charAt(0) + day.slice(1).toLowerCase();
}

function getFileTag(fileName) {
  const lower = (fileName || '').toLowerCase();
  if (lower.endsWith('.pdf')) return <span className="tag tag-pdf">PDF</span>;
  if (lower.endsWith('.pptx')) return <span className="tag tag-ppt">PPTX</span>;
  if (lower.endsWith('.ppt')) return <span className="tag tag-ppt">PPT</span>;
  return null;
}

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
      setError('');
      const res = await request('/api/student/dashboard');
      if (res && res.data) {
        setDashboard(res.data);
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
      await downloadFile(`/api/student/materials/${material.id}/download`, material.fileName);
    } catch (err) {
      setError(`Download failed: ${err.message}`);
    } finally {
      setDownloadingId(null);
    }
  }

  async function handleView(material) {
    try {
      setViewingId(material.id);
      await viewFile(`/api/student/materials/${material.id}/view`);
    } catch (err) {
      setError(`Unable to open preview: ${err.message}`);
    } finally {
      setViewingId(null);
    }
  }

  if (loading) {
    return (
      <div className="state-box" role="status">
        Loading your study library...
      </div>
    );
  }

  if (!dashboard) {
    return (
      <div>
        <Alert type="danger" message={error || 'No dashboard data available.'} onClose={() => setError('')} />
        <button type="button" onClick={loadDashboard} className="btn btn-secondary btn-sm">
          Try again
        </button>
      </div>
    );
  }

  const {
    profile,
    enrolledSubjects,
    recentMaterials,
    upcomingTimetable,
    totalUnits,
    completedUnits,
    overallCompletionPercentage,
  } = dashboard;

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">{profile.fullName}</h1>
          <p className="page-subtitle">
            {profile.branchName && profile.semesterNumber
              ? `${profile.branchName} · Semester ${profile.semesterNumber}`
              : `${profile.email} · Branch and semester not set`}
          </p>
        </div>
        <Link to="/student/materials" className="btn btn-primary btn-sm">
          Browse all materials
        </Link>
      </header>

      {(!profile.branchId || !profile.semesterId) && (
        <div className="alert alert-warning" role="status">
          <span>Select your branch and semester to see your lectures, subjects, and materials.</span>
          <Link to="/student/profile" className="btn btn-secondary btn-sm">
            Complete profile
          </Link>
        </div>
      )}

      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="summary-strip summary-strip-4" aria-label="Semester summary">
        <div className="summary-cell">
          <div className="summary-label">Scheduled lectures</div>
          <div className="summary-value">{upcomingTimetable.length}</div>
          <div className="summary-note">Today or upcoming</div>
        </div>
        <div className="summary-cell">
          <div className="summary-label">Subjects</div>
          <div className="summary-value">{enrolledSubjects.length}</div>
          <div className="summary-note">Current semester</div>
        </div>
        <div className="summary-cell">
          <div className="summary-label">Recent files</div>
          <div className="summary-value">{recentMaterials.length}</div>
          <div className="summary-note">Latest uploads</div>
        </div>
        <div className="summary-cell">
          <div className="summary-label">Syllabus progress</div>
          <div className="summary-value">{overallCompletionPercentage}%</div>
          <div className="summary-note tabular">
            {completedUnits} of {totalUnits} units
          </div>
        </div>
      </div>

      {/* Priority 1: Today's / Upcoming Lectures */}
      <section className="content-section" aria-labelledby="lectures-heading">
        <div className="section-header">
          <h2 id="lectures-heading" className="section-title">
            Lectures
          </h2>
          <Link to="/student/timetable" className="section-link">
            Full timetable
          </Link>
        </div>

        {upcomingTimetable.length === 0 ? (
          <div className="state-box">No lectures scheduled yet.</div>
        ) : (
          <ul className="row-list">
            {upcomingTimetable.map((lec) => (
              <li key={lec.id} className="row-item">
                <div className="row-main">
                  <div className="row-title">
                    <span className="tag tag-code">{lec.subjectCode}</span>
                    <span>{lec.subjectName}</span>
                  </div>
                  <div className="row-meta">
                    <span>{lec.classroom}</span>
                    {lec.facultyName && <span>{lec.facultyName}</span>}
                    {lec.lectureDate && <span className="tabular">{lec.lectureDate}</span>}
                  </div>
                </div>
                <div className="row-side">
                  <span className="muted-text tabular">
                    {lec.startTime.substring(0, 5)}–{lec.endTime.substring(0, 5)}
                  </span>
                  <span className="tag">{formatLabel(lec.dayOfWeek)}</span>
                </div>
              </li>
            ))}
          </ul>
        )}
      </section>

      <div className="split-grid">
        {/* Priority 2: Subjects */}
        <section className="content-section" aria-labelledby="subjects-heading">
          <div className="section-header">
            <h2 id="subjects-heading" className="section-title">
              Subjects
            </h2>
            <Link to="/student/syllabus" className="section-link">
              Syllabus checklist
            </Link>
          </div>

          {enrolledSubjects.length === 0 ? (
            <div className="state-box">No subjects assigned for this semester yet.</div>
          ) : (
            <ul className="row-list">
              {enrolledSubjects.map((sub) => (
                <li key={sub.id} className="row-item">
                  <div className="row-main">
                    <div className="row-title">
                      <span className="tag tag-code">{sub.code}</span>
                      <span>{sub.name}</span>
                    </div>
                  </div>
                  <div className="row-side">
                    <Link
                      to={`/student/materials?subjectId=${sub.id}`}
                      className="btn btn-secondary btn-sm"
                    >
                      Materials
                    </Link>
                    <Link to="/student/syllabus" className="btn btn-secondary btn-sm">
                      Syllabus
                    </Link>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        {/* Priority 3: Recent Files */}
        <section className="content-section" aria-labelledby="recent-files-heading">
          <div className="section-header">
            <h2 id="recent-files-heading" className="section-title">
              Recent files
            </h2>
            <Link to="/student/materials" className="section-link">
              View all
            </Link>
          </div>

          {recentMaterials.length === 0 ? (
            <div className="state-box">No study materials uploaded for this semester yet.</div>
          ) : (
            <ul className="row-list">
              {recentMaterials.map((mat) => (
                <li key={mat.id} className="row-item">
                  <div className="row-main">
                    <div className="row-title">
                      {getFileTag(mat.fileName)}
                      <span>{mat.title}</span>
                    </div>
                    <div className="row-meta">
                      <span>{mat.subjectCode}</span>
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
                      className="btn btn-primary btn-sm"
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
      </div>
    </div>
  );
}
