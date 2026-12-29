import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { request } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import Alert from '../../components/Alert';

const DAYS = [
  { id: 'ALL', label: 'Full week' },
  { id: 'MONDAY', label: 'Mon' },
  { id: 'TUESDAY', label: 'Tue' },
  { id: 'WEDNESDAY', label: 'Wed' },
  { id: 'THURSDAY', label: 'Thu' },
  { id: 'FRIDAY', label: 'Fri' },
  { id: 'SATURDAY', label: 'Sat' },
  { id: 'SUNDAY', label: 'Sun' },
];

const JS_DAYS = ['SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY'];

function formatDay(day) {
  if (!day) return '';
  return day.charAt(0) + day.slice(1).toLowerCase();
}

export default function Timetable() {
  const { user } = useAuth();
  const [timetable, setTimetable] = useState([]);
  const [selectedDay, setSelectedDay] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const todayName = JS_DAYS[new Date().getDay()];

  useEffect(() => {
    if (!user?.branchId || !user?.semesterId) {
      setTimetable([]);
      setLoading(false);
      return;
    }
    loadTimetable();
  }, [selectedDay, user?.branchId, user?.semesterId]);

  async function loadTimetable() {
    try {
      setLoading(true);
      setError('');
      let url = '/api/student/timetable';
      if (selectedDay !== 'ALL') {
        url += `?dayOfWeek=${selectedDay}`;
      }
      const res = await request(url);
      if (res && Array.isArray(res.data)) {
        setTimetable(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load timetable.');
    } finally {
      setLoading(false);
    }
  }

  const grouped = timetable.reduce((acc, entry) => {
    acc[entry.dayOfWeek] = acc[entry.dayOfWeek] || [];
    acc[entry.dayOfWeek].push(entry);
    return acc;
  }, {});

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Timetable</h1>
          <p className="page-subtitle">Weekly lecture schedule for your branch and semester.</p>
        </div>
      </header>

      {(!user?.branchId || !user?.semesterId) && (
        <div className="alert alert-warning" role="status">
          <span>Select your branch and semester to view your lecture timetable.</span>
          <Link to="/student/profile" className="btn btn-secondary btn-sm">
            Complete profile
          </Link>
        </div>
      )}

      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="tab-bar" role="tablist" aria-label="Filter schedule by day">
        {DAYS.map((day) => {
          const isActive = selectedDay === day.id;
          const isToday = day.id === todayName;
          return (
            <button
              key={day.id}
              type="button"
              role="tab"
              aria-selected={isActive}
              onClick={() => setSelectedDay(day.id)}
              className={`tab-btn${isActive ? ' active' : ''}`}
            >
              {day.label}
              {isToday ? ' (Today)' : ''}
            </button>
          );
        })}
      </div>

      {loading ? (
        <div className="state-box" role="status">
          Loading timetable...
        </div>
      ) : timetable.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No lectures scheduled</div>
          <p>There are no classes listed for the selected day.</p>
        </div>
      ) : (
        Object.keys(grouped).map((day) => (
          <section key={day} className="timetable-day-block">
            <div className="section-header">
              <h2 className="section-title">
                {formatDay(day)}
                {day === todayName ? ' (Today)' : ''}
              </h2>
              <span className="subtle-text tabular">
                {grouped[day].length} {grouped[day].length === 1 ? 'class' : 'classes'}
              </span>
            </div>

            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th scope="col">Time</th>
                    <th scope="col">Subject</th>
                    <th scope="col">Room</th>
                    <th scope="col">Faculty</th>
                    <th scope="col">Date</th>
                  </tr>
                </thead>
                <tbody>
                  {grouped[day].map((lec) => (
                    <tr key={lec.id}>
                      <td className="cell-nowrap tabular">
                        {lec.startTime.substring(0, 5)}–{lec.endTime.substring(0, 5)}
                      </td>
                      <td>
                        <div className="cell-primary">{lec.subjectName}</div>
                        <div className="cell-secondary tabular">{lec.subjectCode}</div>
                      </td>
                      <td className="cell-nowrap">{lec.classroom}</td>
                      <td>{lec.facultyName || '—'}</td>
                      <td className="cell-nowrap tabular">{lec.lectureDate || 'Weekly'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        ))
      )}
    </div>
  );
}
