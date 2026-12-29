import React from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';

export default function ContactPage() {
  const { isAuthenticated, user } = useAuth();
  const dashboardPath = user?.role === 'ADMIN' ? '/admin/dashboard' : '/student/dashboard';

  return (
    <div className="public-page">
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>
      <Navbar />

      <main id="main-content" className="landing-main" tabIndex={-1}>
        <section className="about-hero">
          <div className="landing-container">
            <h1 className="about-title">Contact Us</h1>
            <p className="about-lead">
              Need help with your account, branch or semester assignment, or missing study materials? Reach out to the MSU Study Zone administrator.
            </p>
          </div>
        </section>

        <section className="landing-section" aria-labelledby="contact-details-heading">
          <div className="landing-container">
            <div className="section-intro">
              <h2 id="contact-details-heading" className="landing-section-title">
                Contact details
              </h2>
              <p className="landing-section-sub">
                Faculty of Technology &amp; Engineering, The Maharaja Sayajirao University of Baroda.
              </p>
            </div>

            <div className="contact-grid">
              <div className="contact-block">
                <div className="contact-label">Campus Location</div>
                <div className="contact-value">Faculty of Technology &amp; Engineering</div>
                <p className="contact-note">
                  Kalabhavan, Vadodara, Gujarat
                  <br />
                  The Maharaja Sayajirao University of Baroda
                </p>
              </div>

              <div className="contact-block">
                <div className="contact-label">Student Support</div>
                <div className="contact-value">Contact details pending</div>
                <p className="contact-note">
                  Official support email and phone details can be added here by the administrator once confirmed.
                </p>
              </div>
            </div>

            <div className="hero-actions" style={{ justifyContent: 'flex-start', marginTop: '32px' }}>
              {isAuthenticated ? (
                <Link to={dashboardPath} className="btn btn-primary">
                  Open Dashboard
                </Link>
              ) : (
                <>
                  <Link to="/register" className="btn btn-primary">
                    Register
                  </Link>
                  <Link to="/login" className="btn btn-secondary">
                    Sign In
                  </Link>
                </>
              )}
            </div>
          </div>
        </section>
      </main>

      <footer className="site-footer">
        <div className="site-footer-inner">
          <div>
            <span className="site-footer-brand">MSU Study Zone</span>
            <span>Faculty of Technology &amp; Engineering, MSU Baroda</span>
          </div>
          <nav className="site-footer-links" aria-label="Footer navigation">
            <Link to="/">Home</Link>
            <Link to="/about">About</Link>
            <Link to="/contact">Contact</Link>
            {!isAuthenticated && (
              <>
                <Link to="/login">Sign In</Link>
                <Link to="/register">Register</Link>
              </>
            )}
          </nav>
        </div>
      </footer>
    </div>
  );
}
