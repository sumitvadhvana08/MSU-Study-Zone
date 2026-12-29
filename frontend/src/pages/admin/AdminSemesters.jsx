import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';
import Modal from '../../components/Modal';
import { PlusIcon, EditIcon, TrashIcon } from '../../components/Icons';

export default function AdminSemesters() {
  const [branches, setBranches] = useState([]);
  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [semesters, setSemesters] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [modalError, setModalError] = useState('');
  const [success, setSuccess] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingSemester, setEditingSemester] = useState(null);
  const [semesterNumber, setSemesterNumber] = useState(1);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    loadBranches();
  }, []);

  useEffect(() => {
    if (selectedBranchId) {
      loadSemesters(selectedBranchId);
    } else {
      setSemesters([]);
    }
  }, [selectedBranchId]);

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
      setLoading(true);
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      if (res && Array.isArray(res.data)) {
        setSemesters(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load semesters.');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setModalError('');
    setEditingSemester(null);
    setSemesterNumber(semesters.length + 1);
    setIsModalOpen(true);
  }

  function openEditModal(sem) {
    setModalError('');
    setEditingSemester(sem);
    setSemesterNumber(sem.semesterNumber);
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setModalError('');
    setSuccess('');
    setSubmitting(true);

    try {
      if (editingSemester) {
        await request(`/api/admin/semesters/${editingSemester.id}`, {
          method: 'PUT',
          body: JSON.stringify({
            semesterNumber: Number(semesterNumber),
            branchId: Number(selectedBranchId),
          }),
        });
        setSuccess(`Updated Semester ${semesterNumber}.`);
      } else {
        await request('/api/admin/semesters', {
          method: 'POST',
          body: JSON.stringify({
            semesterNumber: Number(semesterNumber),
            branchId: Number(selectedBranchId),
          }),
        });
        setSuccess(`Created Semester ${semesterNumber}.`);
      }

      setIsModalOpen(false);
      await loadSemesters(selectedBranchId);
    } catch (err) {
      setModalError(err.message || 'Operation failed.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, num) {
    if (
      !window.confirm(
        `Delete Semester ${num}? All subjects and materials mapped to this semester will also be deleted.`
      )
    ) {
      return;
    }

    try {
      setError('');
      await request(`/api/admin/semesters/${id}`, { method: 'DELETE' });
      setSuccess(`Deleted Semester ${num}.`);
      await loadSemesters(selectedBranchId);
    } catch (err) {
      setError(err.message || 'Failed to delete semester.');
    }
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Semesters</h1>
          <p className="page-subtitle">Configure semester levels for each branch.</p>
        </div>
        <button
          type="button"
          onClick={openCreateModal}
          disabled={!selectedBranchId}
          className="btn btn-primary btn-sm"
        >
          <PlusIcon size={15} />
          <span>Add semester</span>
        </button>
      </header>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="filter-bar">
        <div className="form-group">
          <label htmlFor="sem-branch-filter" className="form-label">
            Branch
          </label>
          <select
            id="sem-branch-filter"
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
      </div>

      {loading ? (
        <div className="state-box" role="status">
          Loading semesters...
        </div>
      ) : semesters.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No semesters for this branch</div>
          <p>Use Add semester to create one.</p>
        </div>
      ) : (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th scope="col">ID</th>
                <th scope="col">Semester</th>
                <th scope="col">Branch</th>
                <th scope="col" className="cell-actions">Actions</th>
              </tr>
            </thead>
            <tbody>
              {semesters.map((s) => (
                <tr key={s.id}>
                  <td className="tabular cell-nowrap">#{s.id}</td>
                  <td className="cell-primary tabular">Semester {s.semesterNumber}</td>
                  <td>{s.branchName}</td>
                  <td className="cell-actions">
                    <div className="action-group">
                      <button
                        type="button"
                        onClick={() => openEditModal(s)}
                        className="btn btn-secondary btn-sm"
                      >
                        <EditIcon size={14} />
                        <span>Edit</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDelete(s.id, s.semesterNumber)}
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
        title={editingSemester ? 'Edit semester' : 'Add semester'}
        onClose={() => setIsModalOpen(false)}
      >
        <Alert type="danger" message={modalError} onClose={() => setModalError('')} />
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label htmlFor="sem-number" className="form-label">
              Semester number (1 to 12)
            </label>
            <input
              id="sem-number"
              type="number"
              min="1"
              max="12"
              required
              className="form-control tabular"
              value={semesterNumber}
              onChange={(e) => setSemesterNumber(e.target.value)}
            />
          </div>

          <div className="modal-actions">
            <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="btn btn-primary">
              {submitting ? 'Saving...' : editingSemester ? 'Save changes' : 'Create semester'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
