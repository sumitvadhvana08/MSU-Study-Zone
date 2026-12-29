import React, { useState, useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { request } from '../api/client';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';
import Alert from '../components/Alert';

export default function RegisterPage() {
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [branchId, setBranchId] = useState('');
  const [semesterId, setSemesterId] = useState('');

  const [otpRequired, setOtpRequired] = useState(false);
  const [otp, setOtp] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [sendingOtp, setSendingOtp] = useState(false);
  const [resendTimer, setResendTimer] = useState(0);

  const [branches, setBranches] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [loadingBranches, setLoadingBranches] = useState(true);
  const [loadingSemesters, setLoadingSemesters] = useState(false);
  const [branchLoadFailed, setBranchLoadFailed] = useState(false);

  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [googleLoading, setGoogleLoading] = useState(false);

  const { register, googleLogin } = useAuth();
  const navigate = useNavigate();
  const googleBtnRef = useRef(null);

  const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID || '';

  useEffect(() => {
    loadBranches();
    loadEmailConfig();
  }, []);

  useEffect(() => {
    if (resendTimer <= 0) return undefined;
    const id = setTimeout(() => setResendTimer((s) => s - 1), 1000);
    return () => clearTimeout(id);
  }, [resendTimer]);

  useEffect(() => {
    function initGoogle() {
      if (window.google?.accounts?.id && googleClientId && googleBtnRef.current) {
        try {
          window.google.accounts.id.initialize({
            client_id: googleClientId,
            callback: handleGoogleCredentialResponse,
          });
          googleBtnRef.current.innerHTML = '';
          const containerWidth = Math.min(360, googleBtnRef.current.parentElement?.clientWidth || 320);
          window.google.accounts.id.renderButton(googleBtnRef.current, {
            theme: 'outline',
            size: 'large',
            width: containerWidth,
            text: 'continue_with',
            shape: 'rectangular',
          });
        } catch (e) {
          console.error('Failed to initialize Google Sign-In:', e);
        }
      }
    }

    initGoogle();
    const timer = setTimeout(initGoogle, 600);
    return () => clearTimeout(timer);
  }, [googleClientId]);

  async function handleGoogleCredentialResponse(response) {
    if (!response || !response.credential) {
      setError('Google sign-up failed: no credential received.');
      return;
    }
    setGoogleLoading(true);
    setError('');
    try {
      const user = await googleLogin(response.credential);
      if (user.role === 'ADMIN') {
        navigate('/admin/dashboard');
      } else if (!user.branchId || !user.semesterId) {
        navigate('/student/profile');
      } else {
        navigate('/student/dashboard');
      }
    } catch (err) {
      setError(err.message || 'Google authentication failed.');
    } finally {
      setGoogleLoading(false);
    }
  }

  async function loadEmailConfig() {
    try {
      const res = await request('/api/auth/email-config');
      if (res?.data && typeof res.data.otpRequired === 'boolean') {
        setOtpRequired(res.data.otpRequired);
      }
    } catch {
      setOtpRequired(false);
    }
  }

  async function loadBranches() {
    setLoadingBranches(true);
    setBranchLoadFailed(false);
    setError('');
    try {
      const res = await request('/api/public/branches');
      if (res && Array.isArray(res.data)) {
        setBranches(res.data);
        if (res.data.length > 0) {
          setBranchId(String(res.data[0].id));
        } else {
          setBranchId('');
          setError('No academic branches are available yet. Please contact the administrator.');
        }
      } else {
        setBranches([]);
        setBranchLoadFailed(true);
        setError('Received an unexpected response while loading branches.');
      }
    } catch (err) {
      setBranches([]);
      setBranchLoadFailed(true);
      setError(err.message || 'Failed to load university branches. Please verify the backend is running.');
    } finally {
      setLoadingBranches(false);
    }
  }

  useEffect(() => {
    if (!branchId) {
      setSemesters([]);
      setSemesterId('');
      return;
    }

    async function loadSemesters() {
      setLoadingSemesters(true);
      try {
        const res = await request(`/api/public/branches/${branchId}/semesters`);
        if (res && Array.isArray(res.data)) {
          setSemesters(res.data);
          if (res.data.length > 0) {
            setSemesterId(String(res.data[0].id));
          } else {
            setSemesterId('');
          }
        } else {
          setSemesters([]);
          setSemesterId('');
        }
      } catch (err) {
        setSemesters([]);
        setSemesterId('');
        setError(err.message || 'Failed to load semesters for the selected branch.');
      } finally {
        setLoadingSemesters(false);
      }
    }
    loadSemesters();
  }, [branchId]);

  async function handleSendOtp() {
    setError('');
    setSuccess('');
    if (!email.trim()) {
      setError('Please enter your email address first.');
      return;
    }
    setSendingOtp(true);
    try {
      const res = await request('/api/auth/send-otp', {
        method: 'POST',
        body: JSON.stringify({ email: email.trim() }),
      });
      setOtpSent(true);
      setResendTimer(60);
      setSuccess(res?.message || 'Verification code sent to your email.');
    } catch (err) {
      setError(err.message || 'Failed to send verification code.');
    } finally {
      setSendingOtp(false);
    }
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (password !== confirmPassword) {
      setError('Password and Confirm password do not match.');
      return;
    }

    if (!branchId || !semesterId) {
      setError('Please select both your branch and semester.');
      return;
    }

    if (otpRequired && !/^\d{6}$/.test(otp.trim())) {
      setError('Please enter the 6-digit verification code sent to your email.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        fullName,
        email,
        password,
        branchId: Number(branchId),
        semesterId: Number(semesterId),
      };
      if (otpRequired) {
        payload.otp = otp.trim();
      }
      await register(payload);

      setSuccess('Account created. Redirecting to sign in...');
      setTimeout(() => {
        navigate('/login');
      }, 1500);
    } catch (err) {
      setError(err.message || 'Registration failed.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="public-page">
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>
      <Navbar />

      <main id="main-content" className="auth-main" tabIndex={-1}>
        <div className="auth-panel auth-panel-wide">
          <h1 className="auth-title">Student registration</h1>
          <p className="auth-subtitle">
            Choose your branch and current semester to access matching materials and schedules.
          </p>

          <Alert type="danger" message={error} onClose={() => setError('')} />
          {branchLoadFailed && (
            <div className="retry-action">
              <button type="button" onClick={loadBranches} className="btn btn-secondary btn-sm">
                Retry loading branches
              </button>
            </div>
          )}
          <Alert type="success" message={success} onClose={() => setSuccess('')} />

          {googleClientId && (
            <>
              <div className="google-slot">
                <div ref={googleBtnRef} />
              </div>
              {googleLoading && (
                <p className="muted-text auth-status-note">Verifying with Google...</p>
              )}
              <div className="auth-divider">or register with email</div>
            </>
          )}

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label htmlFor="reg-name" className="form-label">
                Full name
              </label>
              <input
                id="reg-name"
                type="text"
                required
                autoComplete="name"
                className="form-control"
                placeholder="e.g. Rahul Patel"
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="reg-email" className="form-label">
                Email address
              </label>
              <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                <input
                  id="reg-email"
                  type="email"
                  required
                  autoComplete="email"
                  className="form-control"
                  style={{ flex: '1 1 200px' }}
                  placeholder="name@msu.ac.in"
                  value={email}
                  onChange={(e) => {
                    setEmail(e.target.value);
                    setOtpSent(false);
                    setOtp('');
                  }}
                />
                {otpRequired && (
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={handleSendOtp}
                    disabled={sendingOtp || resendTimer > 0 || !email.trim()}
                  >
                    {sendingOtp
                      ? 'Sending...'
                      : resendTimer > 0
                      ? `Resend (${resendTimer}s)`
                      : otpSent
                      ? 'Resend code'
                      : 'Send code'}
                  </button>
                )}
              </div>
            </div>

            {otpRequired && (
              <div className="form-group">
                <label htmlFor="reg-otp" className="form-label">
                  Email verification code (6 digits)
                </label>
                <input
                  id="reg-otp"
                  type="text"
                  inputMode="numeric"
                  maxLength={6}
                  required
                  autoComplete="one-time-code"
                  className="form-control tabular"
                  placeholder="Enter 6-digit code"
                  value={otp}
                  onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                />
                <span className="form-hint">
                  Click Send code above to receive a verification code in your inbox.
                </span>
              </div>
            )}

            <div className="form-row">
              <div className="form-group">
                <label htmlFor="reg-password" className="form-label">
                  Password
                </label>
                <input
                  id="reg-password"
                  type="password"
                  required
                  minLength={6}
                  autoComplete="new-password"
                  className="form-control"
                  placeholder="Min 6 characters"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label htmlFor="reg-confirm" className="form-label">
                  Confirm password
                </label>
                <input
                  id="reg-confirm"
                  type="password"
                  required
                  minLength={6}
                  autoComplete="new-password"
                  className="form-control"
                  placeholder="Repeat password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                />
              </div>
            </div>

            <div className="form-row">
              <div className="form-group">
                <label htmlFor="reg-branch" className="form-label">
                  Branch
                </label>
                <select
                  id="reg-branch"
                  className="form-control"
                  value={branchId}
                  onChange={(e) => setBranchId(e.target.value)}
                  required
                  disabled={loadingBranches || branches.length === 0}
                >
                  {loadingBranches ? (
                    <option value="">Loading branches...</option>
                  ) : branches.length === 0 ? (
                    <option value="">No branches available</option>
                  ) : (
                    branches.map((b) => (
                      <option key={b.id} value={b.id}>
                        {b.name}
                      </option>
                    ))
                  )}
                </select>
              </div>

              <div className="form-group">
                <label htmlFor="reg-semester" className="form-label">
                  Semester
                </label>
                <select
                  id="reg-semester"
                  className="form-control"
                  value={semesterId}
                  onChange={(e) => setSemesterId(e.target.value)}
                  required
                  disabled={loadingSemesters || semesters.length === 0}
                >
                  {loadingSemesters ? (
                    <option value="">Loading semesters...</option>
                  ) : semesters.length === 0 ? (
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
              disabled={submitting || loadingBranches || loadingSemesters || !branchId || !semesterId}
              className="btn btn-primary btn-block"
            >
              {submitting ? 'Creating account...' : 'Create account'}
            </button>
          </form>

          <div className="auth-footer">
            Already have an account? <Link to="/login">Sign In</Link>
          </div>
        </div>
      </main>
    </div>
  );
}
