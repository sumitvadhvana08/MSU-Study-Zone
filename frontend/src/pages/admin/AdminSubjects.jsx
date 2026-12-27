import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';

export default function AdminSubjects() {
  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [selectedBranchId, setSelectedBranchId] = useState('');
  const [selectedSemesterId, setSelectedSemesterId] = useState('');

  const [subjects, setSubjects] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Modal State
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingSubject, setEditingSubject] = useState(null);
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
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

  async function loadSubjects() {
    try {
      setLoading(true);
      let url = `/api/admin/subjects?branchId=${selectedBranchId}`;
      if (selectedSemesterId) {
        url += `&semesterId=${selectedSemesterId}`;
      }
      const res = await request(url);
      if (res && res.data) {
        setSubjects(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load subjects');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setEditingSubject(null);
    setName('');
    setCode('');
    setIsModalOpen(true);
  }

  function openEditModal(sub) {
    setEditingSubject(sub);
    setName(sub.name);
    setCode(sub.code);
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');
    setSubmitting(true);

    try {
      if (editingSubject) {
        await request(`/api/admin/subjects/${editingSubject.id}`, {
          method: 'PUT',
          body: JSON.stringify({
            name,
            code,
            branchId: Number(selectedBranchId),
            semesterId: Number(selectedSemesterId),
          }),
        });
        setSuccess(`Subject '${name}' updated successfully`);
      } else {
        await request('/api/admin/subjects', {
          method: 'POST',
          body: JSON.stringify({
            name,
            code,
            branchId: Number(selectedBranchId),
            semesterId: Number(selectedSemesterId),
          }),
        });
        setSuccess(`Subject '${name}' created successfully`);
      }

      setIsModalOpen(false);
      await loadSubjects();
    } catch (err) {
      setError(err.message || 'Operation failed');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, subName) {
    if (!window.confirm(`Are you sure you want to delete subject '${subName}'? All study materials and syllabus units mapped to this subject will also be permanently deleted!`)) {
      return;
    }

    try {
      await request(`/api/admin/subjects/${id}`, { method: 'DELETE' });
      setSuccess(`Subject '${subName}' deleted successfully`);
      await loadSubjects();
    } catch (err) {
      setError(err.message || 'Failed to delete subject');
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">📖 Academic Courses & Subjects</h1>
          <p className="page-subtitle">Assign subjects to branches and semesters with official MSU course codes</p>
        </div>
        <button
          onClick={openCreateModal}
          disabled={!selectedBranchId || !selectedSemesterId}
          className="btn btn-primary btn-sm"
        >
          + Add New Subject
        </button>
      </div>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Branch & Semester Selector Row */}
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
                <option key={b.id} value={b.id}>
                  {b.name}
                </option>
              ))}
            </select>
          </div>

          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Semester Filter</label>
            <select
              className="form-control"
              value={selectedSemesterId}
              onChange={(e) => setSelectedSemesterId(e.target.value)}
              disabled={semesters.length === 0}
            >
              <option value="">All Semesters</option>
              {semesters.map((s) => (
                <option key={s.id} value={s.id}>
                  Semester {s.semesterNumber}
                </option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {loading ? (
        <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading subjects...</div>
      ) : (
        <div className="table-responsive">
          <table className="table">
            <thead>
              <tr>
                <th style={{ width: '60px' }}>ID</th>
                <th>Course Code</th>
                <th>Subject Name</th>
                <th>Branch & Semester</th>
                <th style={{ width: '160px', textAlign: 'right' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {subjects.length === 0 ? (
                <tr>
                  <td colSpan="5" style={{ textAlign: 'center', padding: '30px', color: '#94a3b8' }}>
                    No subjects found for this selection. Click "+ Add New Subject" to create one.
                  </td>
                </tr>
              ) : (
                subjects.map((sub) => (
                  <tr key={sub.id}>
                    <td>#{sub.id}</td>
                    <td><span className="badge badge-primary">{sub.code}</span></td>
                    <td style={{ fontWeight: 600, color: '#0b3c5d' }}>{sub.name}</td>
                    <td>{sub.branchName} · Sem {sub.semesterNumber}</td>
                    <td style={{ textAlign: 'right' }}>
                      <div style={{ display: 'inline-flex', gap: '8px' }}>
                        <button onClick={() => openEditModal(sub)} className="btn btn-secondary btn-sm">
                          Edit
                        </button>
                        <button onClick={() => handleDelete(sub.id, sub.name)} className="btn btn-danger btn-sm">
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
                {editingSubject ? 'Edit Subject' : 'Add New Subject'}
              </h3>
              <button onClick={() => setIsModalOpen(false)} className="modal-close">×</button>
            </div>

            <form onSubmit={handleSubmit}>
              <div className="form-group">
                <label className="form-label">Subject Name</label>
                <input
                  type="text"
                  required
                  className="form-control"
                  placeholder="e.g. Operating Systems"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Course Code</label>
                <input
                  type="text"
                  required
                  className="form-control"
                  placeholder="e.g. CS401"
                  value={code}
                  onChange={(e) => setCode(e.target.value)}
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '20px' }}>
                <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn btn-primary">
                  {submitting ? 'Saving...' : editingSubject ? 'Update Subject' : 'Create Subject'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
