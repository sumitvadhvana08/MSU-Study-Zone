import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';

const DAYS = ['ALL', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

export default function Timetable() {
  const [timetable, setTimetable] = useState([]);
  const [selectedDay, setSelectedDay] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    loadTimetable();
  }, [selectedDay]);

  async function loadTimetable() {
    try {
      setLoading(true);
      let url = '/api/student/timetable';
      if (selectedDay !== 'ALL') {
        url += `?dayOfWeek=${selectedDay}`;
      }
      const res = await request(url);
      if (res && res.data) {
        setTimetable(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load timetable');
    } finally {
      setLoading(false);
    }
  }

  // Group timetable entries by day of week
  const grouped = timetable.reduce((acc, entry) => {
    acc[entry.dayOfWeek] = acc[entry.dayOfWeek] || [];
    acc[entry.dayOfWeek].push(entry);
    return acc;
  }, {});

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">🗓️ Academic Lecture Schedule</h1>
          <p className="page-subtitle">
            Weekly timetable schedule for your enrolled branch and semester
          </p>
        </div>
      </div>

      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Day Filter Tabs */}
      <div style={{ display: 'flex', gap: '8px', overflowX: 'auto', paddingBottom: '12px', marginBottom: '20px' }}>
        {DAYS.map((day) => (
          <button
            key={day}
            onClick={() => setSelectedDay(day)}
            className={`btn btn-sm ${selectedDay === day ? 'btn-primary' : 'btn-secondary'}`}
            style={{ borderRadius: '20px', padding: '6px 16px' }}
          >
            {day === 'ALL' ? 'Full Week' : day.charAt(0) + day.slice(1).toLowerCase()}
          </button>
        ))}
      </div>

      {loading ? (
        <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading lecture timetable...</div>
      ) : timetable.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: '48px', color: '#64748b' }}>
          <div style={{ fontSize: '2.5rem', marginBottom: '12px' }}>⏰</div>
          <h3 style={{ color: '#0b3c5d', marginBottom: '6px' }}>No Lectures Scheduled</h3>
          <p style={{ fontSize: '0.92rem' }}>There are no lectures scheduled for the selected day or time period.</p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
          {Object.keys(grouped).map((day) => (
            <div key={day} className="card" style={{ padding: '20px' }}>
              <div style={{
                display: 'flex',
                alignItems: 'center',
                gap: '10px',
                marginBottom: '16px',
                borderBottom: '2px solid #f1f5f9',
                paddingBottom: '10px'
              }}>
                <span className="badge badge-primary" style={{ fontSize: '0.85rem', padding: '4px 12px' }}>
                  {day}
                </span>
                <span style={{ fontSize: '0.85rem', color: '#64748b' }}>
                  {grouped[day].length} {grouped[day].length === 1 ? 'lecture' : 'lectures'} scheduled
                </span>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(280px, 1fr))', gap: '14px' }}>
                {grouped[day].map((lec) => (
                  <div
                    key={lec.id}
                    style={{
                      padding: '14px',
                      borderRadius: '8px',
                      border: '1px solid #e2e8f0',
                      background: '#f8fafc',
                      display: 'flex',
                      flexDirection: 'column',
                      justifyContent: 'space-between'
                    }}
                  >
                    <div>
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '6px' }}>
                        <span className="badge badge-warning" style={{ fontSize: '0.72rem' }}>
                          {lec.startTime.substring(0, 5)} - {lec.endTime.substring(0, 5)}
                        </span>
                        <span style={{ fontSize: '0.8rem', fontWeight: 600, color: '#0b3c5d' }}>
                          📍 {lec.classroom}
                        </span>
                      </div>

                      <div style={{ fontWeight: 600, fontSize: '0.95rem', color: '#0f172a' }}>
                        {lec.subjectName}
                      </div>
                      <div style={{ fontSize: '0.82rem', color: '#64748b', marginTop: '2px' }}>
                        Code: {lec.subjectCode}
                      </div>
                    </div>

                    {lec.facultyName && (
                      <div style={{ fontSize: '0.78rem', color: '#475569', marginTop: '10px', borderTop: '1px dashed #cbd5e1', paddingTop: '6px' }}>
                        👨‍🏫 Faculty: {lec.facultyName}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
