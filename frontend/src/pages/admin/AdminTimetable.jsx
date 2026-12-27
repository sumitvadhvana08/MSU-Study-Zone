import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

export default function AdminTimetable() {
  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [subjects, setSubjects] = useState([]);

  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [selectedSemesterId, setSelectedSemesterId] = useState('');

  const [timetable, setTimetable] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Modal State
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingEntry, setEditingEntry] = useState(null);

  const [subjectId, setSubjectId] = useState('');
  const [dayOfWeek, setDayOfWeek] = useState('MONDAY');
  const [startTime, setStartTime] = useState('09:30');
  const [endTime, setEndTime] = useState('10:30');
  const [classroom, setClassroom] = useState('Room 204');
  const [facultyName, setFacultyName] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    loadBranches();
  }, []);

  useEffect(() => {
    if (selectedBranchId) {
      loadSemesters(selectedBranchId);
    } else {
      setSemesters([]);
      setSelectedSemesterId('');
    }
  }, [selectedBranchId]);

  useEffect(() => {
    if (selectedBranchId && selectedSemesterId) {
      loadSubjects(selectedBranchId, selectedSemesterId);
      loadTimetable(selectedBranchId, selectedSemesterId);
    } else {
      setSubjects([]);
      setTimetable([]);
    }
  }, [selectedBranchId, selectedSemesterId]);

  async function loadBranches() {
    try {
      const res = await request('/api/admin/branches');
      if (res && res.data) {
        setBranches(res.data);
        if (res.data.length > 0) {
          setSelectedBranchId(res.data[0].id);
        }
      }
    } catch (err) {
      setError('Failed to load branches');
    }
  }

  async function loadSemesters(branchId) {
    try {
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      if (res && res.data) {
        setSemesters(res.data);
        if (res.data.length > 0) {
          setSelectedSemesterId(res.data[0].id);
        } else {
          setSelectedSemesterId('');
        }
      }
    } catch (err) {
      setSemesters([]);
      setSelectedSemesterId('');
    }
  }

  async function loadSubjects(branchId, semesterId) {
    try {
      const res = await request(`/api/admin/subjects?branchId=${branchId}&semesterId=${semesterId}`);
      if (res && res.data) {
        setSubjects(res.data);
        if (res.data.length > 0) {
          setSubjectId(res.data[0].id);
        }
      }
    } catch (err) {
      setSubjects([]);
    }
  }

  async function loadTimetable(branchId, semesterId) {
    try {
      setLoading(true);
      const res = await request(`/api/admin/timetable?branchId=${branchId}&semesterId=${semesterId}`);
      if (res && res.data) {
        setTimetable(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load timetable');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setEditingEntry(null);
    setDayOfWeek('MONDAY');
    setStartTime('09:30');
    setEndTime('10:30');
    setClassroom('Room 204');
    setFacultyName('');
    if (subjects.length > 0) setSubjectId(subjects[0].id);
    setIsModalOpen(true);
  }

  function openEditModal(entry) {
    setEditingEntry(entry);
    setSubjectId(entry.subjectId);
    setDayOfWeek(entry.dayOfWeek);
    setStartTime(entry.startTime.substring(0, 5));
    setEndTime(entry.endTime.substring(0, 5));
    setClassroom(entry.classroom);
    setFacultyName(entry.facultyName || '');
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSubmitting(true);

    const payload = {
      branchId: Number(selectedBranchId),
      semesterId: Number(selectedSemesterId),
      subjectId: Number(subjectId),
      dayOfWeek,
      startTime: startTime.length === 5 ? `${startTime}:00` : startTime,
      endTime: endTime.length === 5 ? `${endTime}:00` : endTime,
      classroom,
      facultyName: facultyName || null,
    };

    try {
      if (editingEntry) {
        await request(`/api/admin/timetable/${editingEntry.id}`, {
          method: 'PUT',
          body: JSON.stringify(payload),
        });
        setSuccess('Timetable entry updated successfully');
      } else {
        await request('/api/admin/timetable', {
          method: 'POST',
          body: JSON.stringify(payload),
        });
        setSuccess('Lecture scheduled successfully');
      }

      setIsModalOpen(false);
      await loadTimetable(selectedBranchId, selectedSemesterId);
    } catch (err) {
      setError(err.message || 'Operation failed');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id) {
    if (!window.confirm('Are you sure you want to delete this lecture from the schedule?')) {
      return;
    }

    try {
      await request(`/api/admin/timetable/${id}`, { method: 'DELETE' });
      setSuccess('Lecture deleted successfully');
      await loadTimetable(selectedBranchId, selectedSemesterId);
    } catch (err) {
      setError(err.message || 'Failed to delete lecture');
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">⏰ Lecture Timetable Scheduling</h1>
          <p className="page-subtitle">Configure lecture schedules, classroom assignments, and faculty designations</p>
        </div>
        <button
          onClick={openCreateModal}
          disabled={!selectedBranchId || !selectedSemesterId || subjects.length === 0}
          className="btn btn-primary btn-sm"
        >
          + Schedule New Lecture
        </button>
      </div>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Selectors */}
      <div className="card" style={{ marginBottom: '20px', padding: '16px 20px' }}>
        <div className="form-row">
          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Branch / Department</label>
            <select
              className="form-control"
              value={selectedBranchId}
              onChange={(e) => setSelectedBranchId(e.target.value)}
            >
              {branches.map((b) => (
                <option key={b.id} value={b.id}>{b.name}</option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Semester</label>
            <select
              className="form-control"
              value={selectedSemesterId}
              onChange={(e) => setSelectedSemesterId(e.target.value)}
              disabled={semesters.length === 0}
            >
              {semesters.map((s) => (
                <option key={s.id} value={s.id}>Semester {s.semesterNumber}</option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {loading ? (
        <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading timetable...</div>
      ) : (
        <div className="table-responsive">
          <table className="table">
            <thead>
              <tr>
                <th style={{ width: '60px' }}>ID</th>
                <th>Day of Week</th>
                <th>Lecture Hours</th>
                <th>Subject & Code</th>
                <th>Classroom</th>
                <th>Faculty</th>
                <th style={{ width: '160px', textAlign: 'right' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {timetable.length === 0 ? (
                <tr>
                  <td colSpan="7" style={{ textAlign: 'center', padding: '30px', color: '#94a3b8' }}>
                    No lectures scheduled for this branch and semester.
                  </td>
                </tr>
              ) : (
                timetable.map((lec) => (
                  <tr key={lec.id}>
                    <td>#{lec.id}</td>
                    <td><span className="badge badge-primary">{lec.dayOfWeek}</span></td>
                    <td style={{ fontWeight: 600 }}>
                      {lec.startTime.substring(0, 5)} - {lec.endTime.substring(0, 5)}
                    </td>
                    <td>
                      <span className="badge badge-warning" style={{ marginRight: '6px' }}>{lec.subjectCode}</span>
                      {lec.subjectName}
                    </td>
                    <td style={{ fontWeight: 600, color: '#0b3c5d' }}>{lec.classroom}</td>
                    <td>{lec.facultyName || '—'}</td>
                    <td style={{ textAlign: 'right' }}>
                      <div style={{ display: 'inline-flex', gap: '8px' }}>
                        <button onClick={() => openEditModal(lec)} className="btn btn-secondary btn-sm">
                          Edit
                        </button>
                        <button onClick={() => handleDelete(lec.id)} className="btn btn-danger btn-sm">
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}

      {/* Modal Dialog */}
      {isModalOpen && (
        <div className="modal-overlay">
          <div className="modal-content">
            <div className="modal-header">
              <h3 style={{ margin: 0, color: '#0b3c5d' }}>
                {editingEntry ? 'Edit Lecture Schedule' : 'Schedule New Lecture'}
              </h3>
              <button onClick={() => setIsModalOpen(false)} className="modal-close">×</button>
            </div>

            <form onSubmit={handleSubmit}>
              <div className="form-group">
                <label className="form-label">Subject</label>
                <select
                  className="form-control"
                  required
                  value={subjectId}
                  onChange={(e) => setSubjectId(e.target.value)}
                >
                  {subjects.map((sub) => (
                    <option key={sub.id} value={sub.id}>
                      {sub.code} - {sub.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="form-group">
                <label className="form-label">Day of Week</label>
                <select
                  className="form-control"
                  required
                  value={dayOfWeek}
                  onChange={(e) => setDayOfWeek(e.target.value)}
                >
                  {DAYS.map((d) => (
                    <option key={d} value={d}>{d}</option>
                  ))}
                </select>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Start Time</label>
                  <input
                    type="time"
                    required
                    className="form-control"
                    value={startTime}
                    onChange={(e) => setStartTime(e.target.value)}
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">End Time</label>
                  <input
                    type="time"
                    required
                    className="form-control"
                    value={endTime}
                    onChange={(e) => setEndTime(e.target.value)}
                  />
                </div>
              </div>

              <div className="form-row">
                <div className="form-group">
                  <label className="form-label">Classroom / Lab</label>
                  <input
                    type="text"
                    required
                    className="form-control"
                    placeholder="e.g. Room 204 or Lab 3"
                    value={classroom}
                    onChange={(e) => setClassroom(e.target.value)}
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Faculty Name (Optional)</label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="e.g. Dr. S. K. Sharma"
                    value={facultyName}
                    onChange={(e) => setFacultyName(e.target.value)}
                  />
                </div>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '20px' }}>
                <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn btn-primary">
                  {submitting ? 'Saving...' : editingEntry ? 'Update Lecture' : 'Save Schedule'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
