package com.msustudyzone.repository;

import com.msustudyzone.dto.UnitProgressResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Spring JdbcTemplate implementation of StudentProgressRepository.
 */
@Repository
public class JdbcStudentProgressRepository implements StudentProgressRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcStudentProgressRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<UnitProgressResponse> findUnitsWithProgressByStudentAndSubject(Long studentId, Long subjectId) {
        String sql = """
                SELECT u.id AS unit_id, u.unit_number, u.unit_title,
                       COALESCE(sp.completed, FALSE) AS completed,
                       sp.completed_at
                FROM syllabus_units u
                LEFT JOIN student_progress sp ON u.id = sp.unit_id AND sp.student_id = ?
                WHERE u.subject_id = ?
                ORDER BY u.unit_number ASC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Long unitId = rs.getLong("unit_id");
            int unitNumber = rs.getInt("unit_number");
            String unitTitle = rs.getString("unit_title");
            boolean completed = rs.getBoolean("completed");
            Timestamp ts = rs.getTimestamp("completed_at");
            LocalDateTime completedAt = ts != null ? ts.toLocalDateTime() : null;

            return new UnitProgressResponse(unitId, unitNumber, unitTitle, completed, completedAt);
        }, studentId, subjectId);
    }

    @Override
    public void upsertProgress(Long studentId, Long unitId, boolean completed) {
        String sql = """
                INSERT INTO student_progress (student_id, unit_id, completed, completed_at)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (student_id, unit_id) DO UPDATE SET
                    completed = EXCLUDED.completed,
                    completed_at = EXCLUDED.completed_at
                """;
        Timestamp completedAt = completed ? Timestamp.valueOf(LocalDateTime.now()) : null;
        jdbcTemplate.update(sql, studentId, unitId, completed, completedAt);
    }

    @Override
    public int countCompletedUnitsByStudent(Long studentId) {
        String sql = "SELECT COUNT(1) FROM student_progress WHERE student_id = ? AND completed = TRUE";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, studentId);
        return Objects.requireNonNullElse(count, 0);
    }

    @Override
    public int countCompletedUnitsForBranchAndSemester(Long studentId, Long branchId, Long semesterId) {
        String sql = """
                SELECT COUNT(sp.id)
                FROM student_progress sp
                JOIN syllabus_units u ON sp.unit_id = u.id
                JOIN subjects sub ON u.subject_id = sub.id
                WHERE sp.student_id = ?
                  AND sp.completed = TRUE
                  AND sub.branch_id = ?
                  AND sub.semester_id = ?
                """;
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, studentId, branchId, semesterId);
        return Objects.requireNonNullElse(count, 0);
    }

    @Override
    public int countTotalUnitsForBranchAndSemester(Long branchId, Long semesterId) {
        String sql = """
                SELECT COUNT(u.id)
                FROM syllabus_units u
                JOIN subjects sub ON u.subject_id = sub.id
                WHERE sub.branch_id = ? AND sub.semester_id = ?
                """;
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, branchId, semesterId);
        return Objects.requireNonNullElse(count, 0);
    }
}
