import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';
import Modal from '../../components/Modal';
import { PlusIcon, EditIcon, TrashIcon } from '../../components/Icons';

export default function AdminSubjects() {
  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [selectedSemesterId, setSelectedSemesterId] = useState('');

  const [subjects, setSubjects] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [modalError, setModalError] = useState('');
  const [success, setSuccess] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingSubject, setEditingSubject] = useState(null);
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [modalBranchId, setModalBranchId] = useState('');
  const [modalSemesterId, setModalSemesterId] = useState('');
  const [modalSemesters, setModalSemesters] = useState([]);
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
    if (selectedBranchId) {
      loadSubjects();
    } else {
      setSubjects([]);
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

  async function loadSubjects() {
    try {
      setLoading(true);
      let url = `/api/admin/subjects?branchId=${selectedBranchId}`;
      if (selectedSemesterId) {
        url += `&semesterId=${selectedSemesterId}`;
      }
      const res = await request(url);
      if (res && Array.isArray(res.data)) {
        setSubjects(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load subjects.');
    } finally {
      setLoading(false);
    }
  }

  async function loadModalSemesters(branchId, preferredSemesterId = '') {
    if (!branchId) {
      setModalSemesters([]);
      setModalSemesterId('');
      return;
    }
    try {
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      const list = res && Array.isArray(res.data) ? res.data : [];
      setModalSemesters(list);
      if (preferredSemesterId && list.some((s) => String(s.id) === String(preferredSemesterId))) {
        setModalSemesterId(String(preferredSemesterId));
      } else if (list.length > 0) {
        setModalSemesterId(String(list[0].id));
      } else {
        setModalSemesterId('');
      }
    } catch (err) {
      setModalSemesters([]);
      setModalSemesterId('');
      setModalError(err.message || 'Failed to load semesters.');
    }
  }

  function openCreateModal() {
    setModalError('');
    setEditingSubject(null);
    setName('');
    setCode('');
    const initBranch = selectedBranchId || (branches[0]?.id ? String(branches[0].id) : '');
    setModalBranchId(String(initBranch));
    loadModalSemesters(initBranch, selectedSemesterId);
    setIsModalOpen(true);
  }

  function openEditModal(sub) {
    setModalError('');
    setEditingSubject(sub);
    setName(sub.name);
    setCode(sub.code);
    setModalBranchId(String(sub.branchId));
    loadModalSemesters(sub.branchId, sub.semesterId);
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setModalError('');
    setSuccess('');

    if (!modalBranchId || !modalSemesterId) {
      setModalError('Please select both a branch and a semester.');
      return;
    }

    setSubmitting(true);

    try {
      if (editingSubject) {
        await request(`/api/admin/subjects/${editingSubject.id}`, {
          method: 'PUT',
          body: JSON.stringify({
            name,
            code,
            branchId: Number(modalBranchId),
            semesterId: Number(modalSemesterId),
          }),
        });
        setSuccess(`Updated subject "${name}".`);
      } else {
        await request('/api/admin/subjects', {
          method: 'POST',
          body: JSON.stringify({
            name,
            code,
            branchId: Number(modalBranchId),
            semesterId: Number(modalSemesterId),
          }),
        });
        setSuccess(`Created subject "${name}".`);
      }

      setIsModalOpen(false);
      await loadSubjects();
    } catch (err) {
      setModalError(err.message || 'Operation failed.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, subName) {
    if (
      !window.confirm(
        `Delete subject "${subName}"? All study materials and syllabus units mapped to this subject will also be deleted.`
      )
    ) {
      return;
    }

    try {
      setError('');
      await request(`/api/admin/subjects/${id}`, { method: 'DELETE' });
      setSuccess(`Deleted subject "${subName}".`);
      await loadSubjects();
    } catch (err) {
      setError(err.message || 'Failed to delete subject.');
    }
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Subjects</h1>
          <p className="page-subtitle">Assign course codes and subjects to each branch and semester.</p>
        </div>
        <button
          type="button"
          onClick={openCreateModal}
          disabled={!selectedBranchId}
          className="btn btn-primary btn-sm"
        >
          <PlusIcon size={15} />
          <span>Add subject</span>
        </button>
      </header>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="filter-bar">
        <div className="form-group">
          <label htmlFor="sub-branch-filter" className="form-label">
            Branch
          </label>
          <select
            id="sub-branch-filter"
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
          <label htmlFor="sub-sem-filter" className="form-label">
            Semester
          </label>
          <select
            id="sub-sem-filter"
            className="form-control"
            value={selectedSemesterId}
            onChange={(e) => setSelectedSemesterId(e.target.value)}
            disabled={semesters.length === 0}
          >
            <option value="">All semesters</option>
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
          Loading subjects...
        </div>
      ) : subjects.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No subjects found</div>
          <p>Use Add subject to create one for this branch and semester.</p>
        </div>
      ) : (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th scope="col">ID</th>
                <th scope="col">Code</th>
                <th scope="col">Subject name</th>
                <th scope="col">Department</th>
                <th scope="col" className="cell-actions">Actions</th>
              </tr>
            </thead>
            <tbody>
              {subjects.map((sub) => (
                <tr key={sub.id}>
                  <td className="tabular cell-nowrap">#{sub.id}</td>
                  <td className="cell-nowrap">
                    <span className="tag tag-code">{sub.code}</span>
                  </td>
                  <td className="cell-primary">{sub.name}</td>
                  <td className="muted-text">
                    {sub.branchName}, Sem {sub.semesterNumber}
                  </td>
                  <td className="cell-actions">
                    <div className="action-group">
                      <button
                        type="button"
                        onClick={() => openEditModal(sub)}
                        className="btn btn-secondary btn-sm"
                      >
                        <EditIcon size={14} />
                        <span>Edit</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDelete(sub.id, sub.name)}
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
        title={editingSubject ? 'Edit subject' : 'Add subject'}
        onClose={() => setIsModalOpen(false)}
      >
        <Alert type="danger" message={modalError} onClose={() => setModalError('')} />
        <form onSubmit={handleSubmit}>
          <div className="form-row">
            <div className="form-group">
              <label htmlFor="sub-modal-branch" className="form-label">
                Branch
              </label>
              <select
                id="sub-modal-branch"
                className="form-control"
                required
                value={modalBranchId}
                onChange={(e) => {
                  const nextBranch = e.target.value;
                  setModalBranchId(nextBranch);
                  loadModalSemesters(nextBranch);
                }}
              >
                <option value="">Select branch</option>
                {branches.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="sub-modal-sem" className="form-label">
                Semester
              </label>
              <select
                id="sub-modal-sem"
                className="form-control"
                required
                value={modalSemesterId}
                onChange={(e) => setModalSemesterId(e.target.value)}
                disabled={modalSemesters.length === 0}
              >
                <option value="">
                  {modalSemesters.length === 0 ? 'No semesters' : 'Select semester'}
                </option>
                {modalSemesters.map((s) => (
                  <option key={s.id} value={s.id}>
                    Semester {s.semesterNumber}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-group">
            <label htmlFor="sub-name" className="form-label">
              Subject name
            </label>
            <input
              id="sub-name"
              type="text"
              required
              className="form-control"
              placeholder="e.g. Operating Systems"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="sub-code" className="form-label">
              Course code
            </label>
            <input
              id="sub-code"
              type="text"
              required
              className="form-control"
              placeholder="e.g. CS401"
              value={code}
              onChange={(e) => setCode(e.target.value)}
            />
          </div>

          <div className="modal-actions">
            <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="btn btn-primary">
              {submitting ? 'Saving...' : editingSubject ? 'Save changes' : 'Create subject'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
