import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';
import Modal from '../../components/Modal';
import { PlusIcon, EditIcon, TrashIcon } from '../../components/Icons';

export default function AdminSyllabus() {
  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [subjects, setSubjects] = useState([]);

  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [selectedSemesterId, setSelectedSemesterId] = useState('');
  const [selectedSubjectId, setSelectedSubjectId] = useState('');

  const [units, setUnits] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [modalError, setModalError] = useState('');
  const [success, setSuccess] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingUnit, setEditingUnit] = useState(null);
  const [unitNumber, setUnitNumber] = useState(1);
  const [unitTitle, setUnitTitle] = useState('');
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
    } else {
      setSubjects([]);
      setSelectedSubjectId('');
    }
  }, [selectedBranchId, selectedSemesterId]);

  useEffect(() => {
    if (selectedSubjectId) {
      loadUnits(selectedSubjectId);
    } else {
      setUnits([]);
    }
  }, [selectedSubjectId]);

  async function loadBranches() {
    try {
      const res = await request('/api/admin/branches');
      if (res && Array.isArray(res.data)) {
        setBranches(res.data);
        if (res.data.length > 0) setSelectedBranchId(String(res.data[0].id));
      }
    } catch (err) {
      setError(err.message || 'Failed to load branches.');
    }
  }

  async function loadSemesters(branchId) {
    try {
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      const list = res && Array.isArray(res.data) ? res.data : [];
      setSemesters(list);
      if (list.length > 0) {
        setSelectedSemesterId(String(list[0].id));
      } else {
        setSelectedSemesterId('');
        setSubjects([]);
        setSelectedSubjectId('');
        setUnits([]);
      }
    } catch (err) {
      setSemesters([]);
      setSelectedSemesterId('');
      setSubjects([]);
      setSelectedSubjectId('');
      setUnits([]);
      setError(err.message || 'Failed to load semesters.');
    }
  }

  async function loadSubjects(branchId, semesterId) {
    try {
      const res = await request(`/api/admin/subjects?branchId=${branchId}&semesterId=${semesterId}`);
      const list = res && Array.isArray(res.data) ? res.data : [];
      setSubjects(list);
      if (list.length > 0) {
        setSelectedSubjectId(String(list[0].id));
      } else {
        setSelectedSubjectId('');
        setUnits([]);
      }
    } catch (err) {
      setSubjects([]);
      setSelectedSubjectId('');
      setUnits([]);
      setError(err.message || 'Failed to load subjects.');
    }
  }

  async function loadUnits(subjectId) {
    try {
      setLoading(true);
      const res = await request(`/api/admin/syllabus/subjects/${subjectId}/units`);
      if (res && Array.isArray(res.data)) {
        setUnits(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load syllabus units.');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setModalError('');
    setEditingUnit(null);
    setUnitNumber(units.length + 1);
    setUnitTitle('');
    setIsModalOpen(true);
  }

  function openEditModal(unit) {
    setModalError('');
    setEditingUnit(unit);
    setUnitNumber(unit.unitNumber);
    setUnitTitle(unit.unitTitle);
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setModalError('');
    setSuccess('');
    setSubmitting(true);

    try {
      if (editingUnit) {
        await request(`/api/admin/syllabus/units/${editingUnit.id}`, {
          method: 'PUT',
          body: JSON.stringify({
            subjectId: Number(selectedSubjectId),
            unitNumber: Number(unitNumber),
            unitTitle,
          }),
        });
        setSuccess(`Updated Unit ${unitNumber}.`);
      } else {
        await request('/api/admin/syllabus/units', {
          method: 'POST',
          body: JSON.stringify({
            subjectId: Number(selectedSubjectId),
            unitNumber: Number(unitNumber),
            unitTitle,
          }),
        });
        setSuccess(`Added Unit ${unitNumber}.`);
      }

      setIsModalOpen(false);
      await loadUnits(selectedSubjectId);
    } catch (err) {
      setModalError(err.message || 'Operation failed.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, num) {
    if (!window.confirm(`Delete Unit ${num}? All student progress for this unit will also be cleared.`)) {
      return;
    }

    try {
      setError('');
      await request(`/api/admin/syllabus/units/${id}`, { method: 'DELETE' });
      setSuccess(`Deleted Unit ${num}.`);
      await loadUnits(selectedSubjectId);
    } catch (err) {
      setError(err.message || 'Failed to delete unit.');
    }
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Syllabus units</h1>
          <p className="page-subtitle">Define units tracked by students for each subject.</p>
        </div>
        <button
          type="button"
          onClick={openCreateModal}
          disabled={!selectedSubjectId}
          className="btn btn-primary btn-sm"
        >
          <PlusIcon size={15} />
          <span>Add unit</span>
        </button>
      </header>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="filter-bar filter-bar-3">
        <div className="form-group">
          <label htmlFor="syl-branch" className="form-label">
            Branch
          </label>
          <select
            id="syl-branch"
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
          <label htmlFor="syl-sem" className="form-label">
            Semester
          </label>
          <select
            id="syl-sem"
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

        <div className="form-group">
          <label htmlFor="syl-sub" className="form-label">
            Subject
          </label>
          <select
            id="syl-sub"
            className="form-control"
            value={selectedSubjectId}
            onChange={(e) => setSelectedSubjectId(e.target.value)}
            disabled={subjects.length === 0}
          >
            {subjects.length === 0 && <option value="">No subjects</option>}
            {subjects.map((sub) => (
              <option key={sub.id} value={sub.id}>
                {sub.code} — {sub.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      {loading ? (
        <div className="state-box" role="status">
          Loading syllabus units...
        </div>
      ) : units.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No syllabus units yet</div>
          <p>Use Add unit to add topics for the selected subject.</p>
        </div>
      ) : (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th scope="col">ID</th>
                <th scope="col">Unit</th>
                <th scope="col">Title</th>
                <th scope="col">Subject</th>
                <th scope="col" className="cell-actions">Actions</th>
              </tr>
            </thead>
            <tbody>
              {units.map((u) => (
                <tr key={u.id}>
                  <td className="tabular cell-nowrap">#{u.id}</td>
                  <td className="cell-nowrap">
                    <span className="tag tag-code">Unit {u.unitNumber}</span>
                  </td>
                  <td className="cell-primary">{u.unitTitle}</td>
                  <td className="tabular cell-nowrap">{u.subjectCode}</td>
                  <td className="cell-actions">
                    <div className="action-group">
                      <button
                        type="button"
                        onClick={() => openEditModal(u)}
                        className="btn btn-secondary btn-sm"
                      >
                        <EditIcon size={14} />
                        <span>Edit</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDelete(u.id, u.unitNumber)}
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
        title={editingUnit ? 'Edit syllabus unit' : 'Add syllabus unit'}
        onClose={() => setIsModalOpen(false)}
      >
        <Alert type="danger" message={modalError} onClose={() => setModalError('')} />
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label htmlFor="unit-number" className="form-label">
              Unit number
            </label>
            <input
              id="unit-number"
              type="number"
              min="1"
              required
              className="form-control tabular"
              value={unitNumber}
              onChange={(e) => setUnitNumber(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="unit-title" className="form-label">
              Unit title
            </label>
            <input
              id="unit-title"
              type="text"
              required
              className="form-control"
              placeholder="e.g. Graph algorithms, BFS, and DFS"
              value={unitTitle}
              onChange={(e) => setUnitTitle(e.target.value)}
            />
          </div>

          <div className="modal-actions">
            <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="btn btn-primary">
              {submitting ? 'Saving...' : editingUnit ? 'Save changes' : 'Create unit'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
