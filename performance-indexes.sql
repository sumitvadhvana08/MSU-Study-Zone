-- ==============================================================================
-- MSUStudyZone Optional Performance Indexes (Supabase / PostgreSQL)
-- Run manually in Supabase SQL Editor. Safe to run multiple times (IF NOT EXISTS).
-- Does NOT modify or delete any existing data.
-- ==============================================================================

-- Speeds up recent uploads and subject-scoped study material listings
CREATE INDEX IF NOT EXISTS idx_study_materials_subject_uploaded_at
    ON study_materials (subject_id, uploaded_at DESC);

CREATE INDEX IF NOT EXISTS idx_study_materials_material_type
    ON study_materials (material_type);

-- Speeds up admin dashboard "recent students" ordering
CREATE INDEX IF NOT EXISTS idx_users_role_created_at
    ON users (role, created_at DESC, id DESC);

-- Speeds up timetable queries sorted chronologically by start_time
CREATE INDEX IF NOT EXISTS idx_timetable_branch_sem_day_start
    ON timetable (branch_id, semester_id, day_of_week, start_time);
