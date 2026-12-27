import React, { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { request } from '../api/client';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';
import Alert from '../components/Alert';

export default function RegisterPage() {
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [branchId, setBranchId] = useState('');
  const [semesterId, setSemesterId] = useState('');

  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);

  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const { register } = useAuth();
  const navigate = useNavigate();

  // Load available branches on mount
  useEffect(() => {
    async function loadBranches() {
      try {
        const res = await request('/api/public/branches');
        if (res && res.data) {
          setBranches(res.data);
          if (res.data.length > 0) {
            setBranchId(res.data[0].id);
          }
        }
      } catch (err) {
        setError('Failed to load university branches');
      }
    }
    loadBranches();
  }, []);

  // Reload semesters whenever selected branch changes
  useEffect(() => {
    if (!branchId) {
      setSemesters([]);
      setSemesterId('');
      return;
    }

    async function loadSemesters() {
      try {
        const res = await request(`/api/public/branches/${branchId}/semesters`);
        if (res && res.data) {
          setSemesters(res.data);
          if (res.data.length > 0) {
            setSemesterId(res.data[0].id);
          } else {
            setSemesterId('');
          }
        }
      } catch (err) {
        setSemesters([]);
        setSemesterId('');
      }
    }
    loadSemesters();
  }, [branchId]);

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (!branchId || !semesterId) {
      setError('Please select both your academic branch and semester');
      return;
    }

    setSubmitting(true);
    try {
      await register({
        fullName,
        email,
        password,
        branchId: Number(branchId),
        semesterId: Number(semesterId),
      });

      setSuccess('Account created successfully! Redirecting to login...');
      setTimeout(() => {
        navigate('/login');
      }, 1500);
    } catch (err) {
      setError(err.message || 'Registration failed');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', background: '#f8fafc' }}>
      <Navbar />

      <div style={{ flex: 1, display: 'flex', alignItems: 'center', justifyContent: 'center', padding: '32px 16px' }}>
        <div className="card" style={{ maxWidth: '520px', width: '100%', padding: '32px' }}>
          <div style={{ textAlign: 'center', marginBottom: '24px' }}>
            <h2 style={{ fontSize: '1.6rem', color: '#0b3c5d', fontWeight: 700 }}>Student Registration</h2>
            <p style={{ color: '#64748b', fontSize: '0.9rem', marginTop: '4px' }}>
              Register with Maharaja Sayajirao University study portal
            </p>
          </div>

          <Alert type="danger" message={error} onClose={() => setError('')} />
          <Alert type="success" message={success} />

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label className="form-label">Full Name</label>
              <input
                type="text"
                required
                className="form-control"
                placeholder="e.g. Rahul Patel"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">University / Personal Email</label>
              <input
                type="email"
                required
                className="form-control"
                placeholder="student@msu.ac.in"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Password (Min 6 characters)</label>
              <input
                type="password"
                required
                minLength={6}
                className="form-control"
                placeholder="••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>

            <div className="form-row">
              <div className="form-group">
                <label className="form-label">Branch / Department</label>
                <select
                  className="form-control"
                  value={branchId}
                  onChange={(e) => setBranchId(e.target.value)}
                  required
                >
                  {branches.map((b) => (
                    <option key={b.id} value={b.id}>
                      {b.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="form-group">
                <label className="form-label">Current Semester</label>
                <select
                  className="form-control"
                  value={semesterId}
                  onChange={(e) => setSemesterId(e.target.value)}
                  required
                  disabled={semesters.length === 0}
                >
                  {semesters.length === 0 ? (
                    <option value="">No semesters</option>
                  ) : (
                    semesters.map((s) => (
                      <option key={s.id} value={s.id}>
                        Semester {s.semesterNumber}
                      </option>
                    ))
                  )}
                </select>
              </div>
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="btn btn-primary"
              style={{ width: '100%', padding: '11px', marginTop: '12px' }}
            >
              {submitting ? 'Creating Account...' : 'Complete Registration'}
            </button>
          </form>

          <div style={{ textAlign: 'center', marginTop: '20px', fontSize: '0.88rem', color: '#64748b' }}>
            Already have an account?{' '}
            <Link to="/login" style={{ fontWeight: 600, color: '#1d65a6' }}>
              Sign In
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
