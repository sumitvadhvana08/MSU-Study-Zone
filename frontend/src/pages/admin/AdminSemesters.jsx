import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';

export default function AdminSemesters() {
  const [branches, setBranches] = useState([]);
  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [semesters, setSemesters] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Modal State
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
      setLoading(true);
      const res = await request(`/api/admin/semesters?branchId=${branchId}`);
      if (res && res.data) {
        setSemesters(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load semesters');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setEditingSemester(null);
    setSemesterNumber(semesters.length + 1);
    setIsModalOpen(true);
  }

  function openEditModal(sem) {
    setEditingSemester(sem);
    setSemesterNumber(sem.semesterNumber);
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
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
        setSuccess(`Semester ${semesterNumber} updated successfully`);
      } else {
        await request('/api/admin/semesters', {
          method: 'POST',
          body: JSON.stringify({
            semesterNumber: Number(semesterNumber),
            branchId: Number(selectedBranchId),
          }),
        });
        setSuccess(`Semester ${semesterNumber} created successfully`);
      }

      setIsModalOpen(false);
      await loadSemesters(selectedBranchId);
    } catch (err) {
      setError(err.message || 'Operation failed');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, num) {
    if (!window.confirm(`Are you sure you want to delete Semester ${num}? All subjects and materials mapped to this semester will also be deleted!`)) {
      return;
    }

    try {
      await request(`/api/admin/semesters/${id}`, { method: 'DELETE' });
      setSuccess(`Semester ${num} deleted successfully`);
      await loadSemesters(selectedBranchId);
    } catch (err) {
      setError(err.message || 'Failed to delete semester');
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">🔢 Academic Semesters</h1>
          <p className="page-subtitle">Configure semester levels mapped to university departments</p>
        </div>
        <button
          onClick={openCreateModal}
          disabled={!selectedBranchId}
          className="btn btn-primary btn-sm"
        >
          + Add New Semester
        </button>
      </div>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Branch Selector */}
      <div className="card" style={{ marginBottom: '20px', padding: '16px 20px' }}>
        <div style={{ maxWidth: '400px' }}>
          <label className="form-label">Select Branch / Department</label>
          <select
            className="form-control"
            value={selectedBranchId}
            onChange={(e) => setSelectedBranchId(e.target.value)}
          >
            {branches.map((b) => (
              <option key={b.id} value={b.id}>
                {b.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      {loading ? (
        <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading semesters...</div>
      ) : (
        <div className="table-responsive">
          <table className="table">
            <thead>
              <tr>
                <th style={{ width: '60px' }}>ID</th>
                <th>Semester Level</th>
                <th>Assigned Branch</th>
                <th style={{ width: '160px', textAlign: 'right' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {semesters.length === 0 ? (
                <tr>
                  <td colSpan="4" style={{ textAlign: 'center', padding: '30px', color: '#94a3b8' }}>
                    No semesters configured for this branch. Click "+ Add New Semester" to create one.
                  </td>
                </tr>
              ) : (
                semesters.map((s) => (
                  <tr key={s.id}>
                    <td>#{s.id}</td>
                    <td style={{ fontWeight: 600, color: '#0b3c5d' }}>Semester {s.semesterNumber}</td>
                    <td>{s.branchName}</td>
                    <td style={{ textAlign: 'right' }}>
                      <div style={{ display: 'inline-flex', gap: '8px' }}>
                        <button onClick={() => openEditModal(s)} className="btn btn-secondary btn-sm">
                          Edit
                        </button>
                        <button onClick={() => handleDelete(s.id, s.semesterNumber)} className="btn btn-danger btn-sm">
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
                {editingSemester ? 'Edit Semester' : 'Add New Semester'}
              </h3>
              <button onClick={() => setIsModalOpen(false)} className="modal-close">×</button>
            </div>

            <form onSubmit={handleSubmit}>
              <div className="form-group">
                <label className="form-label">Semester Number (1 to 12)</label>
                <input
                  type="number"
                  min="1"
                  max="12"
                  required
                  className="form-control"
                  value={semesterNumber}
                  onChange={(e) => setSemesterNumber(e.target.value)}
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '20px' }}>
                <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn btn-primary">
                  {submitting ? 'Saving...' : editingSemester ? 'Update Semester' : 'Create Semester'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
