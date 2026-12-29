import React from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';

const APP_FEATURES = [
  {
    title: 'Branch & semester organization',
    description:
      'Every student sees subjects, notes, lecture schedules, and syllabus units matched to their selected branch and semester.',
  },
  {
    title: 'Three material categories',
    description:
      'Study files are grouped under each subject as Faculty Material, Senior Notes, and Previous Year Papers.',
  },
  {
    title: 'Preview and download',
    description:
      'Supports PDF, PPT, and PPTX files up to 20 MB per upload, with in-browser preview and direct download.',
  },
  {
    title: 'Timetable & syllabus tracker',
    description:
      'Check weekly or day-wise lecture timings, rooms, and faculty names, and mark syllabus units completed as you study.',
  },
];

export default function AboutPage() {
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
            <h1 className="about-title">About MSU Study Zone</h1>
            <p className="about-lead">
              A focused digital study library built for engineering students at the Faculty of Technology &amp; Engineering, The Maharaja Sayajirao University of Baroda.
            </p>
          </div>
        </section>

        <section className="landing-section" aria-labelledby="msu-heading">
          <div className="landing-container">
            <div className="section-intro">
              <h2 id="msu-heading" className="landing-section-title">
                Faculty of Technology &amp; Engineering, MSU Baroda
              </h2>
            </div>
            <p className="about-prose">
              The Faculty of Technology &amp; Engineering (Kalabhavan) is the engineering faculty of The Maharaja Sayajirao University of Baroda in Vadodara, Gujarat. Across its engineering departments and semesters, students rely on organized lecture slides, handwritten senior notes, past examination papers, and up-to-date class timetables to stay prepared throughout the term.
            </p>
          </div>
        </section>

        <section className="landing-section landing-section-alt" aria-labelledby="app-heading">
          <div className="landing-container">
            <div className="section-intro">
              <h2 id="app-heading" className="landing-section-title">
                About this application
              </h2>
              <p className="landing-section-sub">
                MSU Study Zone brings semester resources into one structured portal with separate student and administrator workflows.
              </p>
            </div>

            <ul className="feature-list-plain">
              {APP_FEATURES.map((item) => (
                <li key={item.title} className="feature-list-item">
                  <h3 className="feature-list-title">{item.title}</h3>
                  <p className="feature-list-desc">{item.description}</p>
                </li>
              ))}
            </ul>

            <div className="hero-actions" style={{ justifyContent: 'flex-start', marginTop: '32px' }}>
              {isAuthenticated ? (
                <Link to={dashboardPath} className="btn btn-primary">
                  Open Dashboard
                </Link>
              ) : (
                <Link to="/register" className="btn btn-primary">
                  Register
                </Link>
              )}
              <Link to="/contact" className="btn btn-secondary">
                Contact Us
              </Link>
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
