-- ==============================================================================
-- MSUStudyZone Reference Seed Data (Supabase / PostgreSQL)
-- Contains ONLY branches and semesters (NO users, passwords, or sample data).
-- Safe to run multiple times (ON CONFLICT DO NOTHING) and syncs ID sequences.
-- Live setup order:
--   1. Run schema.sql
--   2. Run seed-reference.sql
--   3. Register your first account via /register, then promote it to ADMIN
-- ==============================================================================

-- 1. MSU Branches (Faculty of Technology & Engineering - FTE)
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

-- 2. Initial Semesters for Computer Science & Engineering
INSERT INTO semesters (id, semester_number, branch_id) VALUES
(1, 3, 1),
(2, 4, 1)
ON CONFLICT DO NOTHING;

-- 3. Sync PostgreSQL identity sequences after explicit ID inserts
SELECT setval(
    pg_get_serial_sequence('branches', 'id'),
    COALESCE((SELECT MAX(id) FROM branches), 1),
    (SELECT MAX(id) IS NOT NULL FROM branches)
);
SELECT setval(
    pg_get_serial_sequence('semesters', 'id'),
    COALESCE((SELECT MAX(id) FROM semesters), 1),
    (SELECT MAX(id) IS NOT NULL FROM semesters)
);
