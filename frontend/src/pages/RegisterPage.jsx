import React, { useState, useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { request } from '../api/client';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';
import Alert from '../components/Alert';

export default function RegisterPage() {
  // Step: 'form' (registration details) or 'otp' (6-digit email verification)
  const [step, setStep] = useState('form');

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [branchId, setBranchId] = useState('');
  const [semesterId, setSemesterId] = useState('');

  const [otp, setOtp] = useState('');
  const [verifyingOtp, setVerifyingOtp] = useState(false);
  const [resendingOtp, setResendingOtp] = useState(false);
  const [resendTimer, setResendTimer] = useState(0);
  const [accountCreated, setAccountCreated] = useState(false);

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
  const otpInputRef = useRef(null);

  const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID || '';

  useEffect(() => {
    loadBranches();
  }, []);

  useEffect(() => {
    if (resendTimer <= 0) return undefined;
    const id = setTimeout(() => setResendTimer((s) => s - 1), 1000);
    return () => clearTimeout(id);
  }, [resendTimer]);

  useEffect(() => {
    if (step === 'otp' && otpInputRef.current) {
      otpInputRef.current.focus();
    }
  }, [step]);

  useEffect(() => {
    if (step !== 'form') return undefined;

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
  }, [googleClientId, step]);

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

  async function handleFormSubmit(e) {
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

    setSubmitting(true);
    try {
      const normalizedEmail = email.trim().toLowerCase();
      const res = await register({
        fullName: fullName.trim(),
        email: normalizedEmail,
        password,
        branchId: Number(branchId),
        semesterId: Number(semesterId),
      });

      setEmail(res?.data?.email || normalizedEmail);
      setOtp('');
      setAccountCreated(false);
      setResendTimer(res?.data?.resendAfterSeconds ?? 60);
      setStep('otp');
      setSuccess(res?.message || 'Verification code sent to your email.');
    } catch (err) {
      setError(err.message || 'Could not start registration. Please try again.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleVerifyOtp(e) {
    e.preventDefault();
    setError('');
    setSuccess('');

    const trimmedOtp = otp.trim();
    if (!/^\d{6}$/.test(trimmedOtp)) {
      setError('Please enter the 6-digit verification code sent to your email.');
      return;
    }

    setVerifyingOtp(true);
    try {
      const res = await request('/api/auth/verify-otp', {
        method: 'POST',
        body: JSON.stringify({
          email: email.trim().toLowerCase(),
          otp: trimmedOtp,
        }),
      });
      setAccountCreated(true);
      setSuccess(res?.message || 'Email verified. Redirecting to Sign In...');
      setTimeout(() => {
        navigate('/login');
      }, 1500);
    } catch (err) {
      setError(err.message || 'Verification failed. Please check your code and try again.');
    } finally {
      setVerifyingOtp(false);
    }
  }

  async function handleResendOtp() {
    setError('');
    setSuccess('');
    setResendingOtp(true);
    try {
      const res = await request('/api/auth/resend-otp', {
        method: 'POST',
        body: JSON.stringify({ email: email.trim().toLowerCase() }),
      });
      setOtp('');
      setResendTimer(res?.data?.resendAfterSeconds ?? 60);
      setSuccess(res?.message || 'A new verification code has been sent to your email.');
    } catch (err) {
      setError(err.message || 'Could not resend verification code.');
    } finally {
      setResendingOtp(false);
    }
  }

  function handleChangeEmail() {
    setError('');
    setSuccess('');
    setOtp('');
    setAccountCreated(false);
    setStep('form');
  }

  return (
    <div className="public-page">
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>
      <Navbar />

      <main id="main-content" className="auth-main" tabIndex={-1}>
        <div className="auth-panel auth-panel-wide">
          {step === 'form' ? (
            <>
              <h1 className="auth-title">Student registration</h1>
              <p className="auth-subtitle">
                Enter your details below. We will email a 6-digit verification code before creating your account.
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

              <form onSubmit={handleFormSubmit}>
                <div className="form-group">
                  <label htmlFor="reg-name" className="form-label">
                    Full name
                  </label>
                  <input
                    id="reg-name"
                    type="text"
                    required
                    minLength={2}
                    maxLength={100}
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
                  <input
                    id="reg-email"
                    type="email"
                    required
                    autoComplete="email"
                    className="form-control"
                    placeholder="name@msu.ac.in"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                  />
                </div>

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
                      maxLength={50}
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
                      maxLength={50}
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
                  {submitting ? 'Sending verification code...' : 'Continue'}
                </button>
              </form>
            </>
          ) : (
            <>
              <h1 className="auth-title">Verify your email</h1>
              <p className="auth-subtitle">
                Enter the 6-digit code sent to <strong>{email}</strong>. The code expires in 10 minutes.
              </p>

              <Alert type="danger" message={error} onClose={() => setError('')} />
              <Alert type="success" message={success} onClose={() => setSuccess('')} />

              <form onSubmit={handleVerifyOtp}>
                <div className="form-group">
                  <label htmlFor="reg-otp" className="form-label">
                    Verification code
                  </label>
                  <input
                    ref={otpInputRef}
                    id="reg-otp"
                    type="text"
                    inputMode="numeric"
                    pattern="\d{6}"
                    maxLength={6}
                    required
                    disabled={accountCreated}
                    autoComplete="one-time-code"
                    className="form-control otp-input tabular"
                    placeholder="000000"
                    value={otp}
                    onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                  />
                  <span className="form-hint">
                    Check your inbox (and spam folder). You have up to 5 attempts per code.
                  </span>
                </div>

                <button
                  type="submit"
                  disabled={verifyingOtp || accountCreated || otp.length !== 6}
                  className="btn btn-primary btn-block"
                >
                  {accountCreated
                    ? 'Verified — redirecting...'
                    : verifyingOtp
                    ? 'Verifying...'
                    : 'Verify'}
                </button>
              </form>

              {!accountCreated && (
                <div className="otp-actions">
                  <button
                    type="button"
                    className="btn btn-secondary btn-sm"
                    onClick={handleResendOtp}
                    disabled={resendingOtp || resendTimer > 0}
                  >
                    {resendingOtp
                      ? 'Sending...'
                      : resendTimer > 0
                      ? `Resend in ${resendTimer}s`
                      : 'Resend code'}
                  </button>

                  <button
                    type="button"
                    className="otp-change-btn"
                    onClick={handleChangeEmail}
                  >
                    Change email
                  </button>
                </div>
              )}
            </>
          )}

          <div className="auth-footer">
            Already have an account? <Link to="/login">Sign In</Link>
          </div>
        </div>
      </main>
    </div>
  );
}
