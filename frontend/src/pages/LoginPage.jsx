import React, { useState, useEffect, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';
import Alert from '../components/Alert';

export default function LoginPage() {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [googleLoading, setGoogleLoading] = useState(false);

  const { login, googleLogin } = useAuth();
  const navigate = useNavigate();
  const googleBtnRef = useRef(null);

  const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID || '';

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
      setError('Google Sign-In failed: no credential received.');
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

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setSubmitting(true);

    try {
      const user = await login(email, password);
      if (user.role === 'ADMIN') {
        navigate('/admin/dashboard');
      } else if (!user.branchId || !user.semesterId) {
        navigate('/student/profile');
      } else {
        navigate('/student/dashboard');
      }
    } catch (err) {
      setError(err.message || 'Login failed. Please check your credentials.');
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
        <div className="auth-panel">
          <h1 className="auth-title">Sign In</h1>
          <p className="auth-subtitle">
            {googleClientId
              ? 'Use your university email and password, or Google.'
              : 'Use your email address and password.'}
          </p>

          <Alert type="danger" message={error} onClose={() => setError('')} />

          {googleClientId && (
            <>
              <div className="google-slot">
                <div ref={googleBtnRef} />
              </div>
              {googleLoading && (
                <p className="muted-text auth-status-note">
                  Verifying with Google...
                </p>
              )}
              <div className="auth-divider">or sign in with email</div>
            </>
          )}

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label htmlFor="login-email" className="form-label">
                Email address
              </label>
              <input
                id="login-email"
                type="email"
                required
                autoComplete="email"
                className="form-control"
                placeholder="name@msu.ac.in"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="login-password" className="form-label">
                Password
              </label>
              <input
                id="login-password"
                type="password"
                required
                autoComplete="current-password"
                className="form-control"
                placeholder="Enter password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="btn btn-primary btn-block"
            >
              {submitting ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          <div className="auth-footer">
            New student? <Link to="/register">Create an account</Link>
          </div>
        </div>
      </main>
    </div>
  );
}
