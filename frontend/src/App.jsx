import React, { Suspense, lazy } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';

// Eager landing page for fastest initial paint
import LandingPage from './pages/LandingPage';

// Lazy-loaded public pages
const AboutPage = lazy(() => import('./pages/AboutPage'));
const ContactPage = lazy(() => import('./pages/ContactPage'));
const LoginPage = lazy(() => import('./pages/LoginPage'));
const RegisterPage = lazy(() => import('./pages/RegisterPage'));

// Lazy-loaded student pages
const StudentDashboard = lazy(() => import('./pages/student/StudentDashboard'));
const StudyMaterials = lazy(() => import('./pages/student/StudyMaterials'));
const Timetable = lazy(() => import('./pages/student/Timetable'));
const StudentProfile = lazy(() => import('./pages/student/StudentProfile'));

// Lazy-loaded admin pages
const AdminDashboard = lazy(() => import('./pages/admin/AdminDashboard'));
const AdminBranches = lazy(() => import('./pages/admin/AdminBranches'));
const AdminSemesters = lazy(() => import('./pages/admin/AdminSemesters'));
const AdminSubjects = lazy(() => import('./pages/admin/AdminSubjects'));
const AdminMaterials = lazy(() => import('./pages/admin/AdminMaterials'));
const AdminTimetable = lazy(() => import('./pages/admin/AdminTimetable'));
const AdminStudents = lazy(() => import('./pages/admin/AdminStudents'));

function PageFallback() {
  return (
    <div className="state-box" role="status" aria-live="polite">
      Loading page...
    </div>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Suspense fallback={<PageFallback />}>
          <Routes>
            {/* Public Routes */}
            <Route path="/" element={<LandingPage />} />
            <Route path="/about" element={<AboutPage />} />
            <Route path="/contact" element={<ContactPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />

            {/* Student Protected Routes */}
            <Route element={<ProtectedRoute requiredRole="STUDENT" />}>
              <Route path="/student" element={<Navigate to="/student/dashboard" replace />} />
              <Route path="/student/dashboard" element={<StudentDashboard />} />
              <Route path="/student/materials" element={<StudyMaterials />} />
              <Route path="/student/timetable" element={<Timetable />} />
              <Route path="/student/profile" element={<StudentProfile />} />
            </Route>

            {/* Admin Protected Routes */}
            <Route element={<ProtectedRoute requiredRole="ADMIN" />}>
              <Route path="/admin" element={<Navigate to="/admin/dashboard" replace />} />
              <Route path="/admin/dashboard" element={<AdminDashboard />} />
              <Route path="/admin/branches" element={<AdminBranches />} />
              <Route path="/admin/semesters" element={<AdminSemesters />} />
              <Route path="/admin/subjects" element={<AdminSubjects />} />
              <Route path="/admin/materials" element={<AdminMaterials />} />
              <Route path="/admin/timetable" element={<AdminTimetable />} />
              <Route path="/admin/students" element={<AdminStudents />} />
            </Route>

            {/* Fallback */}
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Suspense>
      </AuthProvider>
    </BrowserRouter>
  );
}
