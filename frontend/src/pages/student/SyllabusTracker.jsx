import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';

export default function SyllabusTracker() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [togglingUnitId, setTogglingUnitId] = useState(null);

  useEffect(() => {
    loadProgress();
  }, []);

  async function loadProgress() {
    try {
      setLoading(true);
      setError('');
      const res = await request('/api/student/syllabus');
      if (res && res.data) {
        setData(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load syllabus tracker.');
    } finally {
      setLoading(false);
    }
  }

  async function handleToggle(unitId, currentStatus) {
    try {
      setTogglingUnitId(unitId);
      setError('');
      const nextStatus = !currentStatus;
      await request(`/api/student/syllabus/units/${unitId}/progress`, {
        method: 'PUT',
        body: JSON.stringify({ completed: nextStatus }),
      });

      const res = await request('/api/student/syllabus');
      if (res && res.data) {
        setData(res.data);
      }
    } catch (err) {
      setError(`Could not update progress: ${err.message}`);
    } finally {
      setTogglingUnitId(null);
    }
  }

  if (loading) {
    return (
      <div className="state-box" role="status">
        Loading syllabus checklist...
      </div>
    );
  }

  if (!data) {
    return (
      <div>
        <Alert type="danger" message={error || 'No syllabus data available.'} onClose={() => setError('')} />
        <button type="button" onClick={loadProgress} className="btn btn-secondary btn-sm">
          Try again
        </button>
      </div>
    );
  }

  const { totalSubjects, totalUnits, completedUnits, overallPercentage, subjects } = data;

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Syllabus</h1>
          <p className="page-subtitle">Check off units as you finish studying them.</p>
        </div>
      </header>

      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="progress-summary">
        <div className="progress-summary-top">
          <div>
            <div className="muted-text">Overall completion</div>
            <div className="progress-pct">{overallPercentage}%</div>
          </div>
          <div className="muted-text tabular">
            {completedUnits} of {totalUnits} units · {totalSubjects} subjects
          </div>
        </div>
        <div className="progress-track" role="progressbar" aria-valuenow={overallPercentage} aria-valuemin={0} aria-valuemax={100}>
          <div className="progress-fill" style={{ width: `${overallPercentage}%` }} />
        </div>
      </div>

      {subjects.length === 0 ? (
        <div className="state-box">No subjects found for your current branch and semester.</div>
      ) : (
        subjects.map((sub) => (
          <section key={sub.subjectId} className="subject-group">
            <div className="subject-group-header subject-group-header-spread">
              <div className="subject-header-title-wrap">
                <span className="tag tag-code">{sub.subjectCode}</span>
                <h2 className="subject-group-title">{sub.subjectName}</h2>
              </div>
              <div className="subject-header-progress">
                <span className="muted-text tabular">
                  {sub.completedUnits}/{sub.totalUnits} ({sub.completionPercentage}%)
                </span>
                <div className="progress-track progress-track-sm">
                  <div className="progress-fill" style={{ width: `${sub.completionPercentage}%` }} />
                </div>
              </div>
            </div>

            {sub.units.length === 0 ? (
              <div className="state-box">No syllabus units listed for this subject yet.</div>
            ) : (
              <div className="checklist">
                {sub.units.map((unit) => (
                  <label
                    key={unit.unitId}
                    className={`checklist-row${unit.completed ? ' done' : ''}`}
                  >
                    <input
                      type="checkbox"
                      className="checklist-input"
                      checked={unit.completed}
                      disabled={togglingUnitId === unit.unitId}
                      onChange={() => handleToggle(unit.unitId, unit.completed)}
                    />
                    <span className="checklist-text">
                      <span className="checklist-unit-num">Unit {unit.unitNumber}</span>
                      {unit.unitTitle}
                    </span>
                    {unit.completed && <span className="tag tag-active">Done</span>}
                  </label>
                ))}
              </div>
            )}
          </section>
        ))
      )}
    </div>
  );
}
