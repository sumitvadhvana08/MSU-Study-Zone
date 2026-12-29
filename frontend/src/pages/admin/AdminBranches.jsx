import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';
import Modal from '../../components/Modal';
import { PlusIcon, EditIcon, TrashIcon } from '../../components/Icons';

export default function AdminBranches() {
  const [branches, setBranches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [modalError, setModalError] = useState('');
  const [success, setSuccess] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingBranch, setEditingBranch] = useState(null);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    loadBranches();
  }, []);

  async function loadBranches() {
    try {
      setLoading(true);
      const res = await request('/api/admin/branches');
      if (res && Array.isArray(res.data)) {
        setBranches(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load branches.');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setModalError('');
    setEditingBranch(null);
    setName('');
    setDescription('');
    setIsModalOpen(true);
  }

  function openEditModal(branch) {
    setModalError('');
    setEditingBranch(branch);
    setName(branch.name);
    setDescription(branch.description || '');
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setModalError('');
    setSuccess('');
    setSubmitting(true);

    try {
      if (editingBranch) {
        await request(`/api/admin/branches/${editingBranch.id}`, {
          method: 'PUT',
          body: JSON.stringify({ name, description }),
        });
        setSuccess(`Updated branch "${name}".`);
      } else {
        await request('/api/admin/branches', {
          method: 'POST',
          body: JSON.stringify({ name, description }),
        });
        setSuccess(`Created branch "${name}".`);
      }

      setIsModalOpen(false);
      await loadBranches();
    } catch (err) {
      setModalError(err.message || 'Operation failed.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, branchName) {
    if (
      !window.confirm(
        `Delete branch "${branchName}"? All semesters, subjects, materials, and timetable entries for this branch will also be removed.`
      )
    ) {
      return;
    }

    try {
      setError('');
      await request(`/api/admin/branches/${id}`, { method: 'DELETE' });
      setSuccess(`Deleted branch "${branchName}".`);
      await loadBranches();
    } catch (err) {
      setError(err.message || 'Failed to delete branch.');
    }
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Branches</h1>
          <p className="page-subtitle">Add or edit academic departments.</p>
        </div>
        <button type="button" onClick={openCreateModal} className="btn btn-primary btn-sm">
          <PlusIcon size={15} />
          <span>Add branch</span>
        </button>
      </header>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      {loading ? (
        <div className="state-box" role="status">
          Loading branches...
        </div>
      ) : branches.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No branches yet</div>
          <p>Use Add branch to create your first department.</p>
        </div>
      ) : (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th scope="col">ID</th>
                <th scope="col">Branch name</th>
                <th scope="col">Description</th>
                <th scope="col" className="cell-actions">Actions</th>
              </tr>
            </thead>
            <tbody>
              {branches.map((b) => (
                <tr key={b.id}>
                  <td className="tabular cell-nowrap">#{b.id}</td>
                  <td className="cell-primary">{b.name}</td>
                  <td className="muted-text">{b.description || '—'}</td>
                  <td className="cell-actions">
                    <div className="action-group">
                      <button
                        type="button"
                        onClick={() => openEditModal(b)}
                        className="btn btn-secondary btn-sm"
                      >
                        <EditIcon size={14} />
                        <span>Edit</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDelete(b.id, b.name)}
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
        title={editingBranch ? 'Edit branch' : 'Add branch'}
        onClose={() => setIsModalOpen(false)}
      >
        <Alert type="danger" message={modalError} onClose={() => setModalError('')} />
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label htmlFor="branch-name" className="form-label">
              Branch name
            </label>
            <input
              id="branch-name"
              type="text"
              required
              className="form-control"
              placeholder="e.g. Electrical Engineering"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="branch-desc" className="form-label">
              Description (optional)
            </label>
            <textarea
              id="branch-desc"
              className="form-control"
              placeholder="Department details"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div className="modal-actions">
            <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={submitting} className="btn btn-primary">
              {submitting ? 'Saving...' : editingBranch ? 'Save changes' : 'Create branch'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
