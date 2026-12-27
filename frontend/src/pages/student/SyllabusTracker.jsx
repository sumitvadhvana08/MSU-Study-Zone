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
      const res = await request('/api/student/syllabus');
      if (res && res.data) {
        setData(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load syllabus tracker');
    } finally {
      setLoading(false);
    }
  }

  async function handleToggle(unitId, currentStatus) {
    try {
      setTogglingUnitId(unitId);
      const nextStatus = !currentStatus;
      await request(`/api/student/syllabus/units/${unitId}/progress`, {
        method: 'PUT',
        body: JSON.stringify({ completed: nextStatus }),
      });

      // Reload fresh progress from server to recalculate exact percentages
      const res = await request('/api/student/syllabus');
      if (res && res.data) {
        setData(res.data);
      }
    } catch (err) {
      alert(`Could not update progress: ${err.message}`);
    } finally {
      setTogglingUnitId(null);
    }
  }

  if (loading) {
    return <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading syllabus tracker...</div>;
  }

  if (!data) {
    return <Alert type="danger" message={error || 'No syllabus data available'} />;
  }

  const { totalSubjects, totalUnits, completedUnits, overallPercentage, subjects } = data;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">🎯 Syllabus Completion Tracker</h1>
          <p className="page-subtitle">
            Check off completed instructional units to track exam preparation progress in real time
          </p>
        </div>
      </div>

      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Overall Progress Banner */}
      <div className="card" style={{ marginBottom: '24px', background: 'linear-gradient(135deg, #0b3c5d, #1d65a6)', color: '#ffffff' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '16px' }}>
          <div>
            <div style={{ fontSize: '0.88rem', textTransform: 'uppercase', letterSpacing: '0.08em', opacity: 0.85, fontWeight: 600 }}>
              Overall Semester Progress
            </div>
            <div style={{ fontSize: '2.5rem', fontWeight: 800, marginTop: '2px' }}>
              {overallPercentage}%
            </div>
            <div style={{ fontSize: '0.9rem', opacity: 0.9 }}>
              {completedUnits} of {totalUnits} total syllabus units marked complete
            </div>
          </div>

          <div style={{ textAlign: 'right' }}>
            <span style={{
              background: 'rgba(255,255,255,0.2)',
              padding: '6px 14px',
              borderRadius: '20px',
              fontSize: '0.85rem',
              fontWeight: 600
            }}>
              {totalSubjects} Active Subjects
            </span>
          </div>
        </div>

        <div className="progress-container" style={{ height: '12px', background: 'rgba(255,255,255,0.25)', marginTop: '16px' }}>
          <div className="progress-bar" style={{ width: `${overallPercentage}%`, background: '#ffd166' }}></div>
        </div>
      </div>

      {/* Subject-Wise Unit Breakdown */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: '20px' }}>
        {subjects.map((sub) => (
          <div key={sub.subjectId} className="card">
            <div style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              flexWrap: 'wrap',
              gap: '12px',
              borderBottom: '1px solid #e2e8f0',
              paddingBottom: '14px',
              marginBottom: '16px'
            }}>
              <div>
                <span className="badge badge-primary" style={{ marginRight: '8px' }}>
                  {sub.subjectCode}
                </span>
                <span style={{ fontWeight: 700, fontSize: '1.15rem', color: '#0b3c5d' }}>
                  {sub.subjectName}
                </span>
              </div>

              <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                <span style={{ fontSize: '0.9rem', fontWeight: 600, color: '#475569' }}>
                  {sub.completedUnits} / {sub.totalUnits} Units ({sub.completionPercentage}%)
                </span>
                <div style={{ width: '100px' }} className="progress-container">
                  <div className="progress-bar" style={{ width: `${sub.completionPercentage}%` }}></div>
                </div>
              </div>
            </div>

            {/* Units Checklist */}
            {sub.units.length === 0 ? (
              <p style={{ color: '#94a3b8', fontSize: '0.88rem' }}>No syllabus units listed yet for this subject.</p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                {sub.units.map((unit) => (
                  <label
                    key={unit.unitId}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: '14px',
                      padding: '10px 14px',
                      borderRadius: '8px',
                      background: unit.completed ? '#ecfdf5' : '#f8fafc',
                      border: `1px solid ${unit.completed ? '#a7f3d0' : '#e2e8f0'}`,
                      cursor: togglingUnitId === unit.unitId ? 'wait' : 'pointer',
                      transition: 'all 0.15s ease'
                    }}
                  >
                    <input
                      type="checkbox"
                      checked={unit.completed}
                      disabled={togglingUnitId === unit.unitId}
                      onChange={() => handleToggle(unit.unitId, unit.completed)}
                      style={{ width: '18px', height: '18px', cursor: 'pointer', accentColor: '#10b981' }}
                    />
                    <div style={{ flex: 1 }}>
                      <span style={{
                        fontWeight: 600,
                        marginRight: '8px',
                        color: unit.completed ? '#065f46' : '#0b3c5d',
                        textDecoration: unit.completed ? 'line-through' : 'none'
                      }}>
                        Unit {unit.unitNumber}:
                      </span>
                      <span style={{
                        color: unit.completed ? '#047857' : '#334155',
                        textDecoration: unit.completed ? 'line-through' : 'none'
                      }}>
                        {unit.unitTitle}
                      </span>
                    </div>

                    {unit.completed && (
                      <span className="badge badge-success" style={{ fontSize: '0.7rem' }}>
                        Done
                      </span>
                    )}
                  </label>
                ))}
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
