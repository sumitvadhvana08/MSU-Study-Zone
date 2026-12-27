import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';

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
  const [success, setSuccess] = useState('');

  // Modal State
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
      if (res && res.data) {
        setBranches(res.data);
        if (res.data.length > 0) setSelectedBranchId(res.data[0].id);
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
        if (res.data.length > 0) setSelectedSemesterId(res.data[0].id);
      }
    } catch (err) {
      setSemesters([]);
    }
  }

  async function loadSubjects(branchId, semesterId) {
    try {
      const res = await request(`/api/admin/subjects?branchId=${branchId}&semesterId=${semesterId}`);
      if (res && res.data) {
        setSubjects(res.data);
        if (res.data.length > 0) setSelectedSubjectId(res.data[0].id);
      }
    } catch (err) {
      setSubjects([]);
    }
  }

  async function loadUnits(subjectId) {
    try {
      setLoading(true);
      const res = await request(`/api/admin/syllabus/subjects/${subjectId}/units`);
      if (res && res.data) {
        setUnits(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load syllabus units');
    } finally {
      setLoading(false);
    }
  }

  function openCreateModal() {
    setEditingUnit(null);
    setUnitNumber(units.length + 1);
    setUnitTitle('');
    setIsModalOpen(true);
  }

  function openEditModal(unit) {
    setEditingUnit(unit);
    setUnitNumber(unit.unitNumber);
    setUnitTitle(unit.unitTitle);
    setIsModalOpen(true);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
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
        setSuccess(`Unit ${unitNumber} updated successfully`);
      } else {
        await request('/api/admin/syllabus/units', {
          method: 'POST',
          body: JSON.stringify({
            subjectId: Number(selectedSubjectId),
            unitNumber: Number(unitNumber),
            unitTitle,
          }),
        });
        setSuccess(`Unit ${unitNumber} added successfully`);
      }

      setIsModalOpen(false);
      await loadUnits(selectedSubjectId);
    } catch (err) {
      setError(err.message || 'Operation failed');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleDelete(id, num) {
    if (!window.confirm(`Are you sure you want to delete Unit ${num}? All student progress tracked for this unit will also be cleared!`)) {
      return;
    }

    try {
      await request(`/api/admin/syllabus/units/${id}`, { method: 'DELETE' });
      setSuccess(`Unit ${num} deleted successfully`);
      await loadUnits(selectedSubjectId);
    } catch (err) {
      setError(err.message || 'Failed to delete unit');
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">📝 Instructional Syllabus Units</h1>
          <p className="page-subtitle">Configure unit modules and topics tracked across each academic course</p>
        </div>
        <button
          onClick={openCreateModal}
          disabled={!selectedSubjectId}
          className="btn btn-primary btn-sm"
        >
          + Add Syllabus Unit
        </button>
      </div>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Selectors */}
      <div className="card" style={{ marginBottom: '20px', padding: '16px 20px' }}>
        <div className="form-row">
          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Branch</label>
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

          <div className="form-group" style={{ margin: 0 }}>
            <label className="form-label">Subject</label>
            <select
              className="form-control"
              value={selectedSubjectId}
              onChange={(e) => setSelectedSubjectId(e.target.value)}
              disabled={subjects.length === 0}
            >
              {subjects.map((sub) => (
                <option key={sub.id} value={sub.id}>{sub.code} - {sub.name}</option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {loading ? (
        <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Loading syllabus units...</div>
      ) : (
        <div className="table-responsive">
          <table className="table">
            <thead>
              <tr>
                <th style={{ width: '60px' }}>ID</th>
                <th style={{ width: '120px' }}>Unit #</th>
                <th>Unit Title / Instructional Modules</th>
                <th>Subject</th>
                <th style={{ width: '160px', textAlign: 'right' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {units.length === 0 ? (
                <tr>
                  <td colSpan="5" style={{ textAlign: 'center', padding: '30px', color: '#94a3b8' }}>
                    No syllabus units found for this subject. Click "+ Add Syllabus Unit" to create one.
                  </td>
                </tr>
              ) : (
                units.map((u) => (
                  <tr key={u.id}>
                    <td>#{u.id}</td>
                    <td><span className="badge badge-primary">Unit {u.unitNumber}</span></td>
                    <td style={{ fontWeight: 600, color: '#0b3c5d' }}>{u.unitTitle}</td>
                    <td>{u.subjectCode}</td>
                    <td style={{ textAlign: 'right' }}>
                      <div style={{ display: 'inline-flex', gap: '8px' }}>
                        <button onClick={() => openEditModal(u)} className="btn btn-secondary btn-sm">
                          Edit
                        </button>
                        <button onClick={() => handleDelete(u.id, u.unitNumber)} className="btn btn-danger btn-sm">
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
                {editingUnit ? 'Edit Syllabus Unit' : 'Add New Syllabus Unit'}
              </h3>
              <button onClick={() => setIsModalOpen(false)} className="modal-close">×</button>
            </div>

            <form onSubmit={handleSubmit}>
              <div className="form-group">
                <label className="form-label">Unit Number</label>
                <input
                  type="number"
                  min="1"
                  required
                  className="form-control"
                  value={unitNumber}
                  onChange={(e) => setUnitNumber(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Unit Title / Description</label>
                <input
                  type="text"
                  required
                  className="form-control"
                  placeholder="e.g. Graph Algorithms, Shortest Path and BFS/DFS"
                  value={unitTitle}
                  onChange={(e) => setUnitTitle(e.target.value)}
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '20px' }}>
                <button type="button" onClick={() => setIsModalOpen(false)} className="btn btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={submitting} className="btn btn-primary">
                  {submitting ? 'Saving...' : editingUnit ? 'Update Unit' : 'Create Unit'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
