import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import Alert from '../../components/Alert';

export default function StudentProfile() {
  const { user, refreshUser } = useAuth();

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [branchId, setBranchId] = useState(user?.branchId || '');
  const [semesterId, setSemesterId] = useState(user?.semesterId || '');

  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);

  // Password fields
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');

  const [profileMsg, setProfileMsg] = useState('');
  const [profileError, setProfileError] = useState('');
  const [pwdMsg, setPwdMsg] = useState('');
  const [pwdError, setPwdError] = useState('');

  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPwd, setSavingPwd] = useState(false);

  useEffect(() => {
    loadBranches();
  }, []);

  useEffect(() => {
    if (branchId) {
      loadSemesters(branchId);
    }
  }, [branchId]);

  async function loadBranches() {
    try {
      const res = await request('/api/public/branches');
      if (res && res.data) {
        setBranches(res.data);
      }
    } catch (err) {
      console.error(err);
    }
  }

  async function loadSemesters(bId) {
    try {
      const res = await request(`/api/public/branches/${bId}/semesters`);
      if (res && res.data) {
        setSemesters(res.data);
      }
    } catch (err) {
      console.error(err);
    }
  }

  async function handleProfileSubmit(e) {
    e.preventDefault();
    setProfileMsg('');
    setProfileError('');
    setSavingProfile(true);

    try {
      await request('/api/student/profile', {
        method: 'PUT',
        body: JSON.stringify({
          fullName,
          branchId: Number(branchId),
          semesterId: Number(semesterId),
        }),
      });
      setProfileMsg('Profile updated successfully!');
      await refreshUser();
    } catch (err) {
      setProfileError(err.message || 'Failed to update profile');
    } finally {
      setSavingProfile(false);
    }
  }

  async function handlePasswordSubmit(e) {
    e.preventDefault();
    setPwdMsg('');
    setPwdError('');
    setSavingPwd(true);

    try {
      await request('/api/student/profile/password', {
        method: 'PUT',
        body: JSON.stringify({ currentPassword, newPassword }),
      });
      setPwdMsg('Password updated successfully!');
      setCurrentPassword('');
      setNewPassword('');
    } catch (err) {
      setPwdError(err.message || 'Failed to change password');
    } finally {
      setSavingPwd(false);
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">👤 Student Profile & Settings</h1>
          <p className="page-subtitle">Manage your personal details, academic department, and account security</p>
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))', gap: '24px' }}>
        
        {/* Profile Card */}
        <div className="card">
          <h2 className="card-title">Academic Profile</h2>
          {user?.pictureUrl && (
            <div style={{ display: 'flex', alignItems: 'center', gap: '16px', marginBottom: '20px', padding: '12px', background: '#f8fafc', borderRadius: '8px', border: '1px solid #e2e8f0' }}>
              <img
                src={user.pictureUrl}
                alt={user.fullName}
                referrerPolicy="no-referrer"
                style={{ width: '56px', height: '56px', borderRadius: '50%', objectFit: 'cover', border: '2px solid #0b3c5d' }}
              />
              <div>
                <div style={{ fontWeight: 600, color: '#0b3c5d', fontSize: '0.95rem' }}>{user.fullName}</div>
                <div style={{ fontSize: '0.78rem', color: '#64748b' }}>
                  Authenticated via <strong style={{ color: '#16a34a' }}>Google Account</strong>
                </div>
              </div>
            </div>
          )}
          <Alert type="success" message={profileMsg} />
          <Alert type="danger" message={profileError} onClose={() => setProfileError('')} />

          <form onSubmit={handleProfileSubmit}>
            <div className="form-group">
              <label className="form-label">Full Name</label>
              <input
                type="text"
                required
                className="form-control"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">Email Address (Registered)</label>
              <input
                type="email"
                disabled
                className="form-control"
                value={user?.email || ''}
                style={{ background: '#f1f5f9', cursor: 'not-allowed' }}
              />
              <span style={{ fontSize: '0.75rem', color: '#94a3b8' }}>Email cannot be changed after registration.</span>
            </div>

            <div className="form-group">
              <label className="form-label">Branch / Department</label>
              <select
                className="form-control"
                value={branchId}
                onChange={(e) => {
                  setBranchId(e.target.value);
                  setSemesterId('');
                }}
                required
              >
                <option value="">Select Branch</option>
                {branches.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label className="form-label">Semester</label>
              <select
                className="form-control"
                value={semesterId}
                onChange={(e) => setSemesterId(e.target.value)}
                required
                disabled={semesters.length === 0}
              >
                <option value="">Select Semester</option>
                {semesters.map((s) => (
                  <option key={s.id} value={s.id}>
                    Semester {s.semesterNumber}
                  </option>
                ))}
              </select>
            </div>

            <button type="submit" disabled={savingProfile} className="btn btn-primary" style={{ marginTop: '8px' }}>
              {savingProfile ? 'Saving Changes...' : 'Save Profile Changes'}
            </button>
          </form>
        </div>

        {/* Change Password Card */}
        <div className="card">
          <h2 className="card-title">Security & Password</h2>
          <Alert type="success" message={pwdMsg} />
          <Alert type="danger" message={pwdError} onClose={() => setPwdError('')} />

          <form onSubmit={handlePasswordSubmit}>
            <div className="form-group">
              <label className="form-label">Current Password</label>
              <input
                type="password"
                required
                className="form-control"
                placeholder="••••••••"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label">New Password (Min 6 characters)</label>
              <input
                type="password"
                required
                minLength={6}
                className="form-control"
                placeholder="••••••••"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
              />
            </div>

            <button type="submit" disabled={savingPwd} className="btn btn-secondary" style={{ marginTop: '8px' }}>
              {savingPwd ? 'Updating Password...' : 'Update Password'}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
