import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { request } from '../api/client';
import { useAuth } from '../context/AuthContext';
import Navbar from '../components/Navbar';
import Alert from '../components/Alert';
import {
  BookIcon,
  FileIcon,
  LayersIcon,
  CalendarIcon,
  ArrowRightIcon,
} from '../components/Icons';

const STEPS = [
  {
    number: '01',
    title: 'Register your account',
    description:
      'Create a student account with your name, email, password, branch, and current semester.',
  },
  {
    number: '02',
    title: 'Open your semester library',
    description:
      'Subjects and study materials are filtered to your branch and semester, grouped into three categories.',
  },
  {
    number: '03',
    title: 'View, download, and track',
    description:
      'Preview or download PDF, PPT, and PPTX files up to 20 MB, check your timetable, and mark syllabus units done.',
  },
];

const FAQS = [
  {
    question: 'Who can access study materials?',
    answer:
      'Registered students can view subjects, materials, lecture timetables, and syllabus units matched to their selected branch and semester.',
  },
  {
    question: 'What file types and sizes are supported?',
    answer:
      'Administrators can upload PDF, PPT, and PPTX documents up to 20 MB per file. Students can preview supported files in the browser or download them.',
  },
  {
    question: 'Can I change my branch or semester later?',
    answer:
      'Yes. After signing in, open your Profile page to update your name, branch, or semester at any time.',
  },
  {
    question: 'Can I sign in with Google?',
    answer:
      'Google Sign-In appears on the Sign In page when configured for the deployment. You can always register and sign in with your email and password.',
  },
];

export default function LandingPage() {
  const { isAuthenticated, user } = useAuth();
  const [branches, setBranches] = useState([]);
  const [loadingBranches, setLoadingBranches] = useState(true);
  const [branchError, setBranchError] = useState('');
  const [campusPhotoFailed, setCampusPhotoFailed] = useState(false);
  const [previewFailed, setPreviewFailed] = useState(false);

  const isAdmin = user?.role === 'ADMIN';
  const dashboardPath = isAdmin ? '/admin/dashboard' : '/student/dashboard';

  function protectedHref(studentPath, adminPath) {
    if (!isAuthenticated) return '/login';
    return isAdmin ? adminPath : studentPath;
  }

  const offerings = [
    {
      title: 'Faculty Material',
      description: 'Official lecture slides and course PDFs organized by subject.',
      to: protectedHref('/student/materials?category=FACULTY_MATERIAL', '/admin/materials'),
      icon: BookIcon,
    },
    {
      title: 'Senior Notes',
      description: 'Handwritten notes shared across batches for exam revision.',
      to: protectedHref('/student/materials?category=SENIOR_NOTES', '/admin/materials'),
      icon: FileIcon,
    },
    {
      title: 'Previous Year Papers',
      description: 'Past question papers grouped under each subject.',
      to: protectedHref('/student/materials?category=PREVIOUS_YEAR_PAPERS', '/admin/materials'),
      icon: LayersIcon,
    },
    {
      title: 'Timetable',
      description: 'Daily and weekly class timings, classrooms, and faculty names.',
      to: protectedHref('/student/timetable', '/admin/timetable'),
      icon: CalendarIcon,
    },
  ];

  useEffect(() => {
    loadBranches();
  }, []);

  async function loadBranches() {
    setLoadingBranches(true);
    setBranchError('');
    try {
      const res = await request('/api/public/branches');
      if (res && Array.isArray(res.data)) {
        setBranches(res.data);
      } else {
        setBranches([]);
        setBranchError('Unable to load branches right now.');
      }
    } catch (err) {
      setBranches([]);
      setBranchError(err.message || 'Failed to load branches.');
    } finally {
      setLoadingBranches(false);
    }
  }

  return (
    <div className="public-page">
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>
      <Navbar />

      <main id="main-content" className="landing-main" tabIndex={-1}>
        {/* 1. Hero with /images/msu-campus.jpg and Register / Sign In buttons */}
        <section className="hero-banner" aria-labelledby="hero-heading">
          {!campusPhotoFailed && (
            <img
              src="/images/msu-campus.jpg"
              alt="Faculty of Technology and Engineering campus at MSU Baroda"
              className="hero-banner-img"
              onError={() => setCampusPhotoFailed(true)}
            />
          )}
          <div className="hero-banner-scrim" aria-hidden="true" />
          <div className="hero-banner-content">
            <h1 id="hero-heading" className="hero-banner-title">
              MSU Study Zone
            </h1>
            <p className="hero-banner-lead">
              Study materials, lecture timetables, and syllabus tracking for engineering students at The Maharaja Sayajirao University of Baroda.
            </p>
            <div className="hero-actions">
              {isAuthenticated ? (
                <Link to={dashboardPath} className="btn btn-hero-primary">
                  <span>Open Dashboard</span>
                  <ArrowRightIcon size={16} />
                </Link>
              ) : (
                <>
                  <Link to="/register" className="btn btn-hero-primary">
                    Register
                  </Link>
                  <Link to="/login" className="btn btn-hero-secondary">
                    Sign In
                  </Link>
                </>
              )}
            </div>
          </div>
        </section>

        {/* 2. What you'll find (Split editorial ruled list) */}
        <section className="landing-section" aria-labelledby="find-heading">
          <div className="landing-container split-editorial">
            <div className="split-editorial-lead">
              <h2 id="find-heading" className="landing-section-title">
                What you&apos;ll find
              </h2>
              <p className="landing-section-sub">
                Resources are grouped by your branch, semester, and subject so you can open what you need without digging through folders.
              </p>
            </div>

            <ul className="find-list">
              {offerings.map((item) => {
                const Icon = item.icon;
                return (
                  <li key={item.title} className="find-item">
                    <Link to={item.to} className="find-link">
                      <span className="find-icon">
                        <Icon size={20} />
                      </span>
                      <span className="find-body">
                        <span className="find-title">{item.title}</span>
                        <span className="find-desc">{item.description}</span>
                      </span>
                      <span className="find-arrow">
                        <ArrowRightIcon size={16} />
                      </span>
                    </Link>
                  </li>
                );
              })}
            </ul>
          </div>
        </section>

        {/* 3. 3-step How it works (Horizontal numbered strip) */}
        <section className="landing-section landing-section-alt" aria-labelledby="how-heading">
          <div className="landing-container">
            <div className="section-intro">
              <h2 id="how-heading" className="landing-section-title">
                How it works
              </h2>
            </div>

            <ol className="steps-grid">
              {STEPS.map((step) => (
                <li key={step.number} className="step-item">
                  <span className="step-num tabular">{step.number}</span>
                  <h3 className="step-title">{step.title}</h3>
                  <p className="step-desc">{step.description}</p>
                </li>
              ))}
            </ol>
          </div>
        </section>

        {/* 4. Library screenshot preview (hidden completely if image is missing) */}
        {!previewFailed && (
          <section className="landing-section" aria-labelledby="preview-heading">
            <div className="landing-container">
              <div className="section-intro section-intro-center">
                <h2 id="preview-heading" className="landing-section-title">
                  Inside the study library
                </h2>
                <p className="landing-section-sub">
                  Filter by subject, switch between material types, and view or download files directly.
                </p>
              </div>
              <figure className="preview-frame">
                <img
                  src="/images/library-preview.jpg"
                  alt="Preview of the MSU Study Zone library interface"
                  className="preview-img"
                  onError={() => setPreviewFailed(true)}
                />
              </figure>
            </div>
          </section>
        )}

        {/* 5. Compact branch list from existing public API */}
        <section className="landing-section" aria-labelledby="branches-heading">
          <div className="landing-container">
            <div className="section-intro">
              <h2 id="branches-heading" className="landing-section-title">
                Branches
              </h2>
              <p className="landing-section-sub">
                Departments currently listed in MSU Study Zone.
              </p>
            </div>

            {branchError && (
              <>
                <Alert type="danger" message={branchError} onClose={() => setBranchError('')} />
                <div className="retry-action">
                  <button type="button" onClick={loadBranches} className="btn btn-secondary btn-sm">
                    Retry
                  </button>
                </div>
              </>
            )}

            {loadingBranches ? (
              <div className="state-box" role="status">
                Loading branches...
              </div>
            ) : branches.length === 0 ? (
              !branchError && (
                <div className="state-box">
                  <div className="state-title">No branches listed yet</div>
                  <p>Branches will appear here once added by the administrator.</p>
                </div>
              )
            ) : (
              <ul className="branch-dir">
                {branches.map((branch) => (
                  <li key={branch.id} className="branch-dir-item">
                    <Link
                      to={protectedHref('/student/materials', '/admin/materials')}
                      className="branch-dir-link"
                    >
                      <span className="branch-dir-name">{branch.name}</span>
                      <ArrowRightIcon size={15} />
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </section>

        {/* 6. Short FAQ (accessible native accordion) */}
        <section className="landing-section landing-section-alt" aria-labelledby="faq-heading">
          <div className="landing-container faq-container">
            <div className="section-intro">
              <h2 id="faq-heading" className="landing-section-title">
                Frequently asked questions
              </h2>
            </div>

            <div className="faq-list">
              {FAQS.map((item) => (
                <details key={item.question} className="faq-item">
                  <summary className="faq-summary">{item.question}</summary>
                  <p className="faq-answer">{item.answer}</p>
                </details>
              ))}
            </div>
          </div>
        </section>
      </main>

      {/* 7. Simple Footer */}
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
