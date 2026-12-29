import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';
import Modal from '../../components/Modal';
import { PlusIcon, EditIcon, TrashIcon } from '../../components/Icons';

const DAYS = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

function formatDay(day) {
  if (!day) return '';
  return day.charAt(0) + day.slice(1).toLowerCase();
}

export default function AdminTimetable() {
  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [subjects, setSubjects] = useState([]);

  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [selectedSemesterId, setSelectedSemesterId] = useState('');

  const [timetable, setTimetable] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [modalError, setModalError] = useState('');
  const [success, setSuccess] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingEntry, setEditingEntry] = useState(null);

  const [subjectId, setSubjectId] = useState('');
  const [dayOfWeek, setDayOfWeek] = useState('MONDAY');
  const [lectureDate, setLectureDate] = useState('');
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
      if (res && Array.isArray(res.data)) {
        setBranches(res.data);
        if (res.data.length > 0) {
          setSelectedBranchId(String(res.data[0].id));
        }
      }
    } catch (err) {
      setError(err.message || 'Failed to load branches.');
    }
  }

  async function loadSemesters(branchId) {
    try {
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      if (res && Array.isArray(res.data)) {
        setSemesters(res.data);
        if (res.data.length > 0) {
          setSelectedSemesterId(String(res.data[0].id));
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
      if (res && Array.isArray(res.data)) {
        setSubjects(res.data);
        if (res.data.length > 0) {
          setSubjectId(String(res.data[0].id));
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
      if (res && Array.isArray(res.data)) {
        setTimetable(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load timetable.');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setModalError('');
    setEditingEntry(null);
    setDayOfWeek('MONDAY');
    setLectureDate('');
    setStartTime('09:30');
    setEndTime('10:30');
    setClassroom('Room 204');
    setFacultyName('');
    if (subjects.length > 0) setSubjectId(String(subjects[0].id));
    setIsModalOpen(true);
  }

  function openEditModal(entry) {
    setModalError('');
    setEditingEntry(entry);
    setSubjectId(String(entry.subjectId));
    setDayOfWeek(entry.dayOfWeek);
    setLectureDate(entry.lectureDate || '');
    setStartTime(entry.startTime.substring(0, 5));
    setEndTime(entry.endTime.substring(0, 5));
    setClassroom(entry.classroom);
    setFacultyName(entry.facultyName || '');
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setModalError('');
    setSuccess('');
    setSubmitting(true);

    const payload = {
      branchId: Number(selectedBranchId),
      semesterId: Number(selectedSemesterId),
      subjectId: Number(subjectId),
      dayOfWeek,
      lectureDate: lectureDate || null,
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
        setSuccess('Updated lecture entry.');
      } else {
        await request('/api/admin/timetable', {
          method: 'POST',
          body: JSON.stringify(payload),
        });
        setSuccess('Added lecture to timetable.');
      }

      setIsModalOpen(false);
      await loadTimetable(selectedBranchId, selectedSemesterId);
    } catch (err) {
      setModalError(err.message || 'Operation failed.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id) {
    if (!window.confirm('Delete this lecture from the schedule?')) {
      return;
    }

    try {
      setError('');
      await request(`/api/admin/timetable/${id}`, { method: 'DELETE' });
      setSuccess('Deleted lecture entry.');
      await loadTimetable(selectedBranchId, selectedSemesterId);
    } catch (err) {
      setError(err.message || 'Failed to delete lecture.');
    }
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Timetable</h1>
          <p className="page-subtitle">Manage class timings, rooms, and faculty names.</p>
        </div>
        <button
          type="button"
          onClick={openCreateModal}
          disabled={!selectedBranchId || !selectedSemesterId || subjects.length === 0}
          className="btn btn-primary btn-sm"
        >
          <PlusIcon size={15} />
          <span>Add lecture</span>
        </button>
      </header>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="filter-bar">
        <div className="form-group">
          <label htmlFor="tt-branch" className="form-label">
            Branch
          </label>
          <select
            id="tt-branch"
            className="form-control"
            value={selectedBranchId}
            onChange={(e) => setSelectedBranchId(e.target.value)}
          >
            {branches.length === 0 && <option value="">No branches</option>}
            {branches.map((b) => (
              <option key={b.id} value={b.id}>
                {b.name}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="tt-sem" className="form-label">
            Semester
          </label>
          <select
            id="tt-sem"
            className="form-control"
            value={selectedSemesterId}
            onChange={(e) => setSelectedSemesterId(e.target.value)}
            disabled={semesters.length === 0}
          >
            {semesters.length === 0 && <option value="">No semesters</option>}
            {semesters.map((s) => (
              <option key={s.id} value={s.id}>
                Semester {s.semesterNumber}
              </option>
            ))}
          </select>
        </div>
      </div>

      {loading ? (
        <div className="state-box" role="status">
          Loading timetable...
        </div>
      ) : timetable.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No lectures scheduled</div>
          <p>Use Add lecture to schedule a class for this branch and semester.</p>
        </div>
      ) : (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th scope="col">ID</th>
                <th scope="col">Day</th>
                <th scope="col">Time</th>
                <th scope="col">Subject</th>
                <th scope="col">Room</th>
                <th scope="col">Faculty</th>
                <th scope="col" className="cell-actions">Actions</th>
              </tr>
            </thead>
            <tbody>
              {timetable.map((lec) => (
                <tr key={lec.id}>
                  <td className="tabular cell-nowrap">#{lec.id}</td>
                  <td className="cell-nowrap">
                    <div className="cell-primary">{formatDay(lec.dayOfWeek)}</div>
                    {lec.lectureDate && (
                      <div className="cell-secondary tabular">{lec.lectureDate}</div>
                    )}
                  </td>
                  <td className="cell-nowrap tabular">
                    {lec.startTime.substring(0, 5)}–{lec.endTime.substring(0, 5)}
                  </td>
                  <td>
                    <div className="cell-primary">{lec.subjectName}</div>
                    <div className="cell-secondary tabular">{lec.subjectCode}</div>
                  </td>
                  <td className="cell-nowrap">{lec.classroom}</td>
                  <td>{lec.facultyName || '—'}</td>
                  <td className="cell-actions">
                    <div className="action-group">
                      <button
                        type="button"
                        onClick={() => openEditModal(lec)}
                        className="btn btn-secondary btn-sm"
                      >
                        <EditIcon size={14} />
                        <span>Edit</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDelete(lec.id)}
                        className="btn btn-danger btn-sm"
                      >
                        <TrashIcon size={14} />
                        <span>Delete</span>
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal
        isOpen={isModalOpen}
        title={editingEntry ? 'Edit lecture' : 'Add lecture'}
        onClose={() => setIsModalOpen(false)}
      >
        <Alert type="danger" message={modalError} onClose={() => setModalError('')} />
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label htmlFor="tt-sub" className="form-label">
              Subject
            </label>
            <select
              id="tt-sub"
              className="form-control"
              required
              value={subjectId}
              onChange={(e) => setSubjectId(e.target.value)}
            >
              {subjects.map((sub) => (
                <option key={sub.id} value={sub.id}>
                  {sub.code} — {sub.name}
                </option>
              ))}
            </select>
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="tt-day" className="form-label">
                Day of week
              </label>
              <select
                id="tt-day"
                className="form-control"
                required
                value={dayOfWeek}
                onChange={(e) => setDayOfWeek(e.target.value)}
              >
                {DAYS.map((d) => (
                  <option key={d} value={d}>
                    {formatDay(d)}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="tt-date" className="form-label">
                Specific date (optional)
              </label>
              <input
                id="tt-date"
                type="date"
                className="form-control"
                value={lectureDate}
                onChange={(e) => setLectureDate(e.target.value)}
              />
            </div>
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="tt-start" className="form-label">
                Start time
              </label>
              <input
                id="tt-start"
                type="time"
                required
                className="form-control tabular"
                value={startTime}
                onChange={(e) => setStartTime(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="tt-end" className="form-label">
                End time
              </label>
              <input
                id="tt-end"
                type="time"
                required
                className="form-control tabular"
                value={endTime}
                onChange={(e) => setEndTime(e.target.value)}
              />
            </div>
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="tt-room" className="form-label">
                Classroom or lab
              </label>
              <input
                id="tt-room"
                type="text"
                required
                className="form-control"
                placeholder="e.g. Room 204"
                value={classroom}
                onChange={(e) => setClassroom(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="tt-faculty" className="form-label">
                Faculty name (optional)
              </label>
              <input
                id="tt-faculty"
                type="text"
                className="form-control"
                placeholder="e.g. Dr. S. K. Sharma"
                value={facultyName}
                onChange={(e) => setFacultyName(e.target.value)}
              />
            </div>
          </div>

          <div className="modal-actions">
            <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="btn btn-primary">
              {submitting ? 'Saving...' : editingEntry ? 'Save changes' : 'Add lecture'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
