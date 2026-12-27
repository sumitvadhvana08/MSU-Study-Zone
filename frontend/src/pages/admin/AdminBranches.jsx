import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';

export default function AdminBranches() {
  const [branches, setBranches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Modal State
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
      if (res && res.data) {
        setBranches(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load branches');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setEditingBranch(null);
    setName('');
    setDescription('');
    setIsModalOpen(true);
  }

  function openEditModal(branch) {
    setEditingBranch(branch);
    setName(branch.name);
    setDescription(branch.description || '');
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSubmitting(true);

    try {
      if (editingBranch) {
        await request(`/api/admin/branches/${editingBranch.id}`, {
          method: 'PUT',
          body: JSON.stringify({ name, description }),
        });
        setSuccess(`Branch '${name}' updated successfully`);
      } else {
        await request('/api/admin/branches', {
          method: 'POST',
          body: JSON.stringify({ name, description }),
        });
        setSuccess(`Branch '${name}' created successfully`);
      }

      setIsModalOpen(false);
      await loadBranches();
    } catch (err) {
      setError(err.message || 'Operation failed');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, branchName) {
    if (!window.confirm(`Are you sure you want to delete branch '${branchName}'? All semesters, subjects, materials, and timetable entries for this branch will also be removed!`)) {
      return;
    }

    try {
      await request(`/api/admin/branches/${id}`, { method: 'DELETE' });
      setSuccess(`Branch '${branchName}' deleted successfully`);
      await loadBranches();
    } catch (err) {
      setError(err.message || 'Failed to delete branch');
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">🏛️ Academic Branches & Departments</h1>
          <p className="page-subtitle">Configure engineering departments and faculties for MSU</p>
        </div>
        <button onClick={openCreateModal} className="btn btn-primary btn-sm">
          + Add New Branch
        </button>
      </div>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      {loading ? (
        <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading branches...</div>
      ) : (
        <div className="table-responsive">
          <table className="table">
            <thead>
              <tr>
                <th style={{ width: '60px' }}>ID</th>
                <th>Branch Name</th>
                <th>Description</th>
                <th style={{ width: '160px', textAlign: 'right' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {branches.length === 0 ? (
                <tr>
                  <td colSpan="4" style={{ textAlign: 'center', padding: '30px', color: '#94a3b8' }}>
                    No branches configured. Click "+ Add New Branch" to create one.
                  </td>
                </tr>
              ) : (
                branches.map((b) => (
                  <tr key={b.id}>
                    <td>#{b.id}</td>
                    <td style={{ fontWeight: 600, color: '#0b3c5d' }}>{b.name}</td>
                    <td style={{ color: '#64748b' }}>{b.description || '—'}</td>
                    <td style={{ textAlign: 'right' }}>
                      <div style={{ display: 'inline-flex', gap: '8px' }}>
                        <button onClick={() => openEditModal(b)} className="btn btn-secondary btn-sm">
                          Edit
                        </button>
                        <button onClick={() => handleDelete(b.id, b.name)} className="btn btn-danger btn-sm">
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
                {editingBranch ? 'Edit Academic Branch' : 'Add Academic Branch'}
              </h3>
              <button onClick={() => setIsModalOpen(false)} className="modal-close">×</button>
            </div>

            <form onSubmit={handleSubmit}>
              <div className="form-group">
                <label className="form-label">Branch Name</label>
                <input
                  type="text"
                  required
                  className="form-control"
                  placeholder="e.g. Electrical Engineering"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Description / Faculty Information</label>
                <textarea
                  className="form-control"
                  placeholder="e.g. Department of Electrical Engineering, Faculty of Technology and Engineering..."
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '20px' }}>
                <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn btn-primary">
                  {submitting ? 'Saving...' : editingBranch ? 'Update Branch' : 'Create Branch'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
