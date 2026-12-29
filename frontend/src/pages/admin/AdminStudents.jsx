import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import Alert from '../../components/Alert';
import { SearchIcon } from '../../components/Icons';

export default function AdminStudents() {
  const [students, setStudents] = useState([]);
  const [search, setSearch] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [togglingId, setTogglingId] = useState(null);

  useEffect(() => {
    const timer = setTimeout(() => setDebouncedSearch(search), 300);
    return () => clearTimeout(timer);
  }, [search]);

  useEffect(() => {
    loadStudents();
  }, [debouncedSearch]);

  async function loadStudents() {
    try {
      setLoading(true);
      let url = '/api/admin/students';
      if (debouncedSearch) {
        url += `?search=${encodeURIComponent(debouncedSearch)}`;
      }
      const res = await request(url);
      if (res && Array.isArray(res.data)) {
        setStudents(res.data);
      }
    } catch (err) {
      setError(err.message || 'Failed to load student directory.');
    } finally {
      setLoading(false);
    }
  }

  async function handleToggleActive(student) {
    const action = student.active ? 'deactivate' : 'activate';
    if (!window.confirm(`${action === 'deactivate' ? 'Deactivate' : 'Activate'} ${student.fullName}'s account?`)) {
      return;
    }

    try {
      setTogglingId(student.id);
      setError('');
      await request(`/api/admin/students/${student.id}/active`, {
        method: 'PATCH',
        body: JSON.stringify({ active: !student.active }),
      });

      setSuccess(`${student.fullName}'s account is now ${student.active ? 'inactive' : 'active'}.`);
      await loadStudents();
    } catch (err) {
      setError(err.message || 'Failed to update student status.');
    } finally {
      setTogglingId(null);
    }
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Students</h1>
          <p className="page-subtitle">Search registered students and manage account access.</p>
        </div>
      </header>

      <Alert type="success" message={success} onClose={() => setSuccess('')} />
      <Alert type="danger" message={error} onClose={() => setError('')} />

      <div className="filter-bar">
        <div className="form-group">
          <label htmlFor="st-search" className="form-label">
            Search by name or email
          </label>
          <div className="search-field">
            <span className="search-field-icon">
              <SearchIcon size={15} />
            </span>
            <input
              id="st-search"
              type="search"
              className="form-control"
              placeholder="e.g. Rahul Patel or email"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
        </div>
      </div>

      {loading ? (
        <div className="state-box" role="status">
          Loading students...
        </div>
      ) : students.length === 0 ? (
        <div className="state-box">
          <div className="state-title">No students found</div>
          <p>Try a different name or email search.</p>
        </div>
      ) : (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th scope="col">ID</th>
                <th scope="col">Student</th>
                <th scope="col">Branch</th>
                <th scope="col">Semester</th>
                <th scope="col">Joined</th>
                <th scope="col">Status</th>
                <th scope="col" className="cell-actions">Action</th>
              </tr>
            </thead>
            <tbody>
              {students.map((st) => (
                <tr key={st.id}>
                  <td className="tabular cell-nowrap">#{st.id}</td>
                  <td>
                    <div className="cell-primary">{st.fullName}</div>
                    <div className="cell-secondary">{st.email}</div>
                  </td>
                  <td>{st.branchName || '—'}</td>
                  <td className="cell-nowrap tabular">
                    {st.semesterNumber ? `Sem ${st.semesterNumber}` : '—'}
                  </td>
                  <td className="cell-nowrap tabular muted-text">
                    {st.createdAt ? new Date(st.createdAt).toLocaleDateString() : '—'}
                  </td>
                  <td className="cell-nowrap">
                    <span className={`tag ${st.active ? 'tag-active' : 'tag-inactive'}`}>
                      {st.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td className="cell-actions">
                    <button
                      type="button"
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
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
