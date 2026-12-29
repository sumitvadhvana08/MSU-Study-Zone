import React, { useState, useEffect } from 'react';
import { request } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import Alert from '../../components/Alert';

export default function StudentProfile() {
  const { user, refreshUser } = useAuth();

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [branchId, setBranchId] = useState(user?.branchId ? String(user.branchId) : '');
  const [semesterId, setSemesterId] = useState(user?.semesterId ? String(user.semesterId) : '');

  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');

  const [profileMsg, setProfileMsg] = useState('');
  const [profileError, setProfileError] = useState('');
  const [pwdMsg, setPwdMsg] = useState('');
  const [pwdError, setPwdError] = useState('');

  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPwd, setSavingPwd] = useState(false);

  useEffect(() => {
    setFullName(user?.fullName || '');
    setBranchId(user?.branchId ? String(user.branchId) : '');
    setSemesterId(user?.semesterId ? String(user.semesterId) : '');
  }, [user]);

  useEffect(() => {
    loadBranches();
  }, []);

  useEffect(() => {
    if (branchId) {
      loadSemesters(branchId);
    } else {
      setSemesters([]);
    }
  }, [branchId]);

  async function loadBranches() {
    try {
      const res = await request('/api/public/branches');
      if (res && Array.isArray(res.data)) {
        setBranches(res.data);
      }
    } catch (err) {
      setProfileError(err.message || 'Failed to load academic branches.');
    }
  }

  async function loadSemesters(bId) {
    try {
      const res = await request(`/api/public/branches/${bId}/semesters`);
      if (res && Array.isArray(res.data)) {
        setSemesters(res.data);
      } else {
        setSemesters([]);
      }
    } catch (err) {
      setSemesters([]);
      setProfileError(err.message || 'Failed to load semesters for the selected branch.');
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
      setProfileMsg('Profile saved.');
      await refreshUser();
    } catch (err) {
      setProfileError(err.message || 'Failed to update profile.');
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
      setPwdMsg('Password updated.');
      setCurrentPassword('');
      setNewPassword('');
    } catch (err) {
      setPwdError(err.message || 'Failed to change password.');
    } finally {
      setSavingPwd(false);
    }
  }

  return (
    <div>
      <header className="page-header">
        <div>
          <h1 className="page-title">Profile</h1>
          <p className="page-subtitle">Manage your name, branch, semester, and sign-in password.</p>
        </div>
      </header>

      <div className="split-grid">
        <section className="paper-panel">
          <h2 className="panel-title">Academic details</h2>

          {user?.pictureUrl && (
            <div className="profile-identity">
              <img
                src={user.pictureUrl}
                alt={user.fullName}
                referrerPolicy="no-referrer"
                className="profile-avatar"
              />
              <div>
                <div className="cell-primary">{user.fullName}</div>
                <div className="cell-secondary">Signed in via Google</div>
              </div>
            </div>
          )}

          <Alert type="success" message={profileMsg} onClose={() => setProfileMsg('')} />
          <Alert type="danger" message={profileError} onClose={() => setProfileError('')} />

          <form onSubmit={handleProfileSubmit}>
            <div className="form-group">
              <label htmlFor="prof-name" className="form-label">
                Full name
              </label>
              <input
                id="prof-name"
                type="text"
                required
                className="form-control"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="prof-email" className="form-label">
                Email address
              </label>
              <input
                id="prof-email"
                type="email"
                disabled
                className="form-control"
                value={user?.email || ''}
              />
              <span className="form-hint">Email cannot be changed after registration.</span>
            </div>

            <div className="form-group">
              <label htmlFor="prof-branch" className="form-label">
                Branch
              </label>
              <select
                id="prof-branch"
                className="form-control"
                value={branchId}
                onChange={(e) => {
                  setBranchId(e.target.value);
                  setSemesterId('');
                }}
                required
              >
                <option value="">Select branch</option>
                {branches.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="prof-semester" className="form-label">
                Semester
              </label>
              <select
                id="prof-semester"
                className="form-control"
                value={semesterId}
                onChange={(e) => setSemesterId(e.target.value)}
                required
                disabled={semesters.length === 0}
              >
                <option value="">Select semester</option>
                {semesters.map((s) => (
                  <option key={s.id} value={s.id}>
                    Semester {s.semesterNumber}
                  </option>
                ))}
              </select>
            </div>

            <button type="submit" disabled={savingProfile} className="btn btn-primary">
              {savingProfile ? 'Saving...' : 'Save changes'}
            </button>
          </form>
        </section>

        <section className="paper-panel">
          <h2 className="panel-title">Password</h2>

          {user?.authProvider === 'GOOGLE' ? (
            <p className="muted-text">
              You signed in with your Google account. Password management is handled by Google, so no separate MSU Study Zone password is set.
            </p>
          ) : (
            <>
              <Alert type="success" message={pwdMsg} onClose={() => setPwdMsg('')} />
              <Alert type="danger" message={pwdError} onClose={() => setPwdError('')} />

              <form onSubmit={handlePasswordSubmit}>
                <div className="form-group">
                  <label htmlFor="pwd-current" className="form-label">
                    Current password
                  </label>
                  <input
                    id="pwd-current"
                    type="password"
                    required
                    autoComplete="current-password"
                    className="form-control"
                    placeholder="Enter current password"
                    value={currentPassword}
                    onChange={(e) => setCurrentPassword(e.target.value)}
                  />
                </div>

                <div className="form-group">
                  <label htmlFor="pwd-new" className="form-label">
                    New password
                  </label>
                  <input
                    id="pwd-new"
                    type="password"
                    required
                    minLength={6}
                    autoComplete="new-password"
                    className="form-control"
                    placeholder="Min 6 characters"
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                  />
                </div>

                <button type="submit" disabled={savingPwd} className="btn btn-secondary">
                  {savingPwd ? 'Updating...' : 'Update password'}
                </button>
              </form>
            </>
          )}
        </section>
      </div>
    </div>
  );
}
