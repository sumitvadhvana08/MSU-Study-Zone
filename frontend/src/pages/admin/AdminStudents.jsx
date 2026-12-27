import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';

export default function AdminStudents() {
  const [students, setStudents] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [togglingId, setTogglingId] = useState(null);

  useEffect(() => {
    loadStudents();
  }, [search]);

  async function loadStudents() {
    try {
      setLoading(true);
      let url = '/api/admin/students';
      if (search) {
        url += `?search=${encodeURIComponent(search)}`;
      }
      const res = await request(url);
      if (res && res.data) {
        setStudents(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load student directory');
    } finally {
      setLoading(false);
    }
  }

  async function handleToggleActive(student) {
    const action = student.active ? 'deactivate' : 'activate';
    if (!window.confirm(`Are you sure you want to ${action} ${student.fullName}'s account?`)) {
      return;
    }

    try {
      setTogglingId(student.id);
      await request(`/api/admin/students/${student.id}/active`, {
        method: 'PATCH',
        body: JSON.stringify({ active: !student.active }),
      });

      setSuccess(`Student account for ${student.fullName} has been ${student.active ? 'deactivated' : 'activated'}.`);
      await loadStudents();
    } catch (err) {
      setError(err.message || 'Failed to update student status');
    } finally {
      setTogglingId(null);
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">👥 Student Directory & Governance</h1>
          <p className="page-subtitle">Search, view enrollment details, and manage student account access</p>
        </div>
      </div>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      {/* Search Input */}
      <div className="card" style={{ marginBottom: '20px', padding: '16px 20px' }}>
        <div style={{ maxWidth: '450px' }}>
          <label className="form-label">Search by Student Name or Email</label>
          <input
            type="text"
            className="form-control"
            placeholder="e.g. Rahul Patel or student@msu.ac.in..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      </div>

      {loading ? (
        <div style={{ textAlign: 'center', padding: '40px', color: '#64748b' }}>Searching student directory...</div>
      ) : (
        <div className="table-responsive">
          <table className="table">
            <thead>
              <tr>
                <th style={{ width: '60px' }}>ID</th>
                <th>Full Name & Email</th>
                <th>Enrolled Branch</th>
                <th>Semester</th>
                <th>Registration Date</th>
                <th>Status</th>
                <th style={{ width: '150px', textAlign: 'right' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {students.length === 0 ? (
                <tr>
                  <td colSpan="7" style={{ textAlign: 'center', padding: '30px', color: '#94a3b8' }}>
                    No students match the search criteria.
                  </td>
                </tr>
              ) : (
                students.map((st) => (
                  <tr key={st.id}>
                    <td>#{st.id}</td>
                    <td>
                      <div style={{ fontWeight: 600, color: '#0b3c5d' }}>{st.fullName}</div>
                      <div style={{ fontSize: '0.8rem', color: '#64748b' }}>{st.email}</div>
                    </td>
                    <td>{st.branchName || '—'}</td>
                    <td>{st.semesterNumber ? `Semester ${st.semesterNumber}` : '—'}</td>
                    <td style={{ fontSize: '0.85rem', color: '#64748b' }}>
                      {st.createdAt ? new Date(st.createdAt).toLocaleDateString() : '—'}
                    </td>
                    <td>
                      <span className={`badge ${st.active ? 'badge-success' : 'badge-danger'}`}>
                        {st.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <button
                        onClick={() => handleToggleActive(st)}
                        disabled={togglingId === st.id}
                        className={`btn btn-sm ${st.active ? 'btn-danger' : 'btn-success'}`}
                      >
                        {togglingId === st.id
                          ? 'Updating...'
                          : st.active
                          ? 'Deactivate'
                          : 'Activate'}
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
