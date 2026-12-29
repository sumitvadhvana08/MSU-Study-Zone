import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';

// Public Pages
import LandingPage from './pages/LandingPage';
import AboutPage from './pages/AboutPage';
import ContactPage from './pages/ContactPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';

// Student Pages
import StudentDashboard from './pages/student/StudentDashboard';
import StudyMaterials from './pages/student/StudyMaterials';
import Timetable from './pages/student/Timetable';
import SyllabusTracker from './pages/student/SyllabusTracker';
import StudentProfile from './pages/student/StudentProfile';

// Admin Pages
import AdminDashboard from './pages/admin/AdminDashboard';
import AdminBranches from './pages/admin/AdminBranches';
import AdminSemesters from './pages/admin/AdminSemesters';
import AdminSubjects from './pages/admin/AdminSubjects';
import AdminMaterials from './pages/admin/AdminMaterials';
import AdminTimetable from './pages/admin/AdminTimetable';
import AdminSyllabus from './pages/admin/AdminSyllabus';
import AdminStudents from './pages/admin/AdminStudents';

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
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
            <Route path="/student/syllabus" element={<SyllabusTracker />} />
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
            <Route path="/admin/syllabus" element={<AdminSyllabus />} />
            <Route path="/admin/students" element={<AdminStudents />} />
          </Route>

          {/* Fallback */}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}
