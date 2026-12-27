-- ==============================================================================
-- MSUStudyZone Initial Seed Data (data.sql - Supabase / PostgreSQL)
-- Idempotent inserts with ON CONFLICT DO NOTHING to allow safe restarts
-- Default Passwords:
--   Admin:   Admin@123   (admin@msu.ac.in)
--   Student: Student@123 (student@msu.ac.in)
-- ==============================================================================

-- 1. Seed MSU Branches (Faculty of Technology & Engineering - FTE)
INSERT INTO branches (id, name, description) VALUES
(1, 'Computer Science & Engineering', 'Faculty of Technology and Engineering, The Maharaja Sayajirao University of Baroda'),
(2, 'Electrical Engineering', 'Department of Electrical Engineering, Faculty of Technology & Engineering, MSU Baroda'),
(3, 'Chemical Engineering', 'Department of Chemical Engineering, Faculty of Technology & Engineering, MSU Baroda'),
(4, 'Civil Engineering', 'Department of Civil Engineering, Faculty of Technology & Engineering, MSU Baroda'),
(5, 'Civil Engineering (Irrigation Water Management)', 'Department of Civil Engineering (Specialization: Irrigation Water Management), FTE-MSU Baroda'),
(6, 'Electronics Engineering', 'Department of Electronics Engineering, Faculty of Technology & Engineering, MSU Baroda'),
(7, 'Mechanical Engineering', 'Department of Mechanical Engineering, Faculty of Technology & Engineering, MSU Baroda'),
(8, 'Metallurgical and Materials Engineering', 'Department of Metallurgical and Materials Engineering, Faculty of Technology & Engineering, MSU Baroda'),
(9, 'Textile Engineering', 'Department of Textile Engineering, Faculty of Technology & Engineering, MSU Baroda'),
(10, 'Textile Technology', 'Department of Textile Technology, Faculty of Technology & Engineering, MSU Baroda'),
(11, 'Textile Processing', 'Department of Textile Chemistry & Processing, Faculty of Technology & Engineering, MSU Baroda'),
(12, 'Bachelor of Architecture (B.Arch)', 'Department of Architecture, Faculty of Technology & Engineering, MSU Baroda')
ON CONFLICT DO NOTHING;

-- 2. Seed Semesters for CSE
INSERT INTO semesters (id, semester_number, branch_id) VALUES
(1, 3, 1),
(2, 4, 1)
ON CONFLICT DO NOTHING;

-- 3. Seed Users
-- DatabaseInitializer verifies and refreshes BCrypt hashes for default accounts on startup
INSERT INTO users (id, full_name, email, password_hash, role, branch_id, semester_id, active, created_at) VALUES
(1, 'System Administrator', 'admin@msu.ac.in', '$2a$10$w09y.zLqg3gXb8iZ2U7h7.b1zXh7UjW7B6D8Jv4H5T8fJ9pE0rW6e', 'ADMIN', NULL, NULL, TRUE, CURRENT_TIMESTAMP),
(2, 'Rahul Patel', 'student@msu.ac.in', '$2a$10$w09y.zLqg3gXb8iZ2U7h7.b1zXh7UjW7B6D8Jv4H5T8fJ9pE0rW6e', 'STUDENT', 1, 1, TRUE, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

-- 4. Seed Subjects
-- Semester 3 (ID: 1)
INSERT INTO subjects (id, name, code, branch_id, semester_id) VALUES
(1, 'Data Structures & Algorithms', 'CS301', 1, 1),
(2, 'Database Management Systems', 'CS302', 1, 1),
(3, 'Digital Logic & Computer Architecture', 'CS303', 1, 1),
-- Semester 4 (ID: 2)
(4, 'Operating Systems', 'CS401', 1, 2),
(5, 'Computer Networks', 'CS402', 1, 2),
(6, 'Theory of Computation', 'CS403', 1, 2)
ON CONFLICT DO NOTHING;

-- 5. Seed Syllabus Units
-- Units for CS301: Data Structures & Algorithms
INSERT INTO syllabus_units (id, subject_id, unit_number, unit_title) VALUES
(1, 1, 1, 'Introduction to Data Structures, Arrays and Linked Lists'),
(2, 1, 2, 'Stacks, Queues, Deque and Recursion Techniques'),
(3, 1, 3, 'Trees, Binary Search Trees, AVL Trees and Heaps'),
(4, 1, 4, 'Graph Representations, BFS, DFS and Shortest Paths'),
(5, 1, 5, 'Sorting, Searching Techniques and Hashing Mechanisms'),
-- Units for CS302: Database Management Systems
(6, 2, 1, 'Database System Architecture and ER Data Modeling'),
(7, 2, 2, 'Relational Model, Relational Algebra and Tuple Calculus'),
(8, 2, 3, 'SQL DDL, DML, Complex Queries and Integrity Constraints'),
(9, 2, 4, 'Functional Dependencies and Normalization (1NF to BCNF)'),
(10, 2, 5, 'Transaction Management, ACID, Concurrency Control and Recovery')
ON CONFLICT DO NOTHING;

-- 6. Seed Timetable for Semester 3 CSE (Branch 1, Semester 1)
INSERT INTO timetable (id, branch_id, semester_id, subject_id, day_of_week, lecture_date, start_time, end_time, classroom, faculty_name) VALUES
(1, 1, 1, 1, 'MONDAY', NULL, '09:30:00', '10:30:00', 'Room 204', 'Dr. S. K. Sharma'),
(2, 1, 1, 2, 'MONDAY', NULL, '10:30:00', '11:30:00', 'Room 204', 'Prof. N. V. Mehta'),
(3, 1, 1, 3, 'TUESDAY', NULL, '09:30:00', '10:30:00', 'Lab 3', 'Dr. R. K. Joshi'),
(4, 1, 1, 1, 'WEDNESDAY', NULL, '11:30:00', '12:30:00', 'Room 204', 'Dr. S. K. Sharma'),
(5, 1, 1, 2, 'THURSDAY', NULL, '10:30:00', '11:30:00', 'Room 204', 'Prof. N. V. Mehta'),
(6, 1, 1, 3, 'FRIDAY', NULL, '14:00:00', '15:00:00', 'Room 204', 'Dr. R. K. Joshi')
ON CONFLICT DO NOTHING;

-- 7. Seed Student Progress for Rahul Patel (Student ID: 2)
INSERT INTO student_progress (id, student_id, unit_id, completed, completed_at) VALUES
(1, 2, 1, TRUE, CURRENT_TIMESTAMP),
(2, 2, 2, TRUE, CURRENT_TIMESTAMP),
(3, 2, 6, TRUE, CURRENT_TIMESTAMP)
ON CONFLICT DO NOTHING;

-- 8. Sync PostgreSQL identity sequences after explicit ID inserts
SELECT setval(pg_get_serial_sequence('branches', 'id'), COALESCE((SELECT MAX(id) FROM branches), 1), (SELECT MAX(id) IS NOT NULL FROM branches));
SELECT setval(pg_get_serial_sequence('semesters', 'id'), COALESCE((SELECT MAX(id) FROM semesters), 1), (SELECT MAX(id) IS NOT NULL FROM semesters));
SELECT setval(pg_get_serial_sequence('users', 'id'), COALESCE((SELECT MAX(id) FROM users), 1), (SELECT MAX(id) IS NOT NULL FROM users));
SELECT setval(pg_get_serial_sequence('subjects', 'id'), COALESCE((SELECT MAX(id) FROM subjects), 1), (SELECT MAX(id) IS NOT NULL FROM subjects));
SELECT setval(pg_get_serial_sequence('study_materials', 'id'), COALESCE((SELECT MAX(id) FROM study_materials), 1), (SELECT MAX(id) IS NOT NULL FROM study_materials));
SELECT setval(pg_get_serial_sequence('timetable', 'id'), COALESCE((SELECT MAX(id) FROM timetable), 1), (SELECT MAX(id) IS NOT NULL FROM timetable));
SELECT setval(pg_get_serial_sequence('syllabus_units', 'id'), COALESCE((SELECT MAX(id) FROM syllabus_units), 1), (SELECT MAX(id) IS NOT NULL FROM syllabus_units));
SELECT setval(pg_get_serial_sequence('student_progress', 'id'), COALESCE((SELECT MAX(id) FROM student_progress), 1), (SELECT MAX(id) IS NOT NULL FROM student_progress));
