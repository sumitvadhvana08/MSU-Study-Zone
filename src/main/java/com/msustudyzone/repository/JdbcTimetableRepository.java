package com.msustudyzone.repository;

import com.msustudyzone.model.DayOfWeek;
import com.msustudyzone.model.TimetableEntry;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Time;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Spring JdbcTemplate implementation of TimetableRepository.
 */
@Repository
public class JdbcTimetableRepository implements TimetableRepository {

    private final JdbcTemplate jdbcTemplate;
    private final TimetableRowMapper rowMapper = new TimetableRowMapper();

    public JdbcTimetableRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_BASE = """
            SELECT t.id, t.branch_id, t.semester_id, t.subject_id, t.day_of_week,
                   t.lecture_date, t.start_time, t.end_time, t.classroom, t.faculty_name, t.created_at,
                   b.name AS branch_name, s.semester_number AS semester_number,
                   sub.name AS subject_name, sub.code AS subject_code
            FROM timetable t
            JOIN branches b ON t.branch_id = b.id
            JOIN semesters s ON t.semester_id = s.id
            JOIN subjects sub ON t.subject_id = sub.id
            """;

    @Override
    public Optional<TimetableEntry> findById(Long id) {
        String sql = SELECT_BASE + " WHERE t.id = ?";
        try {
            TimetableEntry entry = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(entry);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<TimetableEntry> findByBranchAndSemester(Long branchId, Long semesterId, DayOfWeek dayOfWeek) {
        StringBuilder sql = new StringBuilder(SELECT_BASE)
                .append(" WHERE t.branch_id = ? AND t.semester_id = ? ");
        List<Object> params = new ArrayList<>();
        params.add(branchId);
        params.add(semesterId);

        if (dayOfWeek != null) {
            sql.append(" AND t.day_of_week = ? ");
            params.add(dayOfWeek.name());
        }

        // Order chronologically by day of week and start_time
        sql.append("""
                ORDER BY CASE t.day_of_week
                    WHEN 'MONDAY' THEN 1
                    WHEN 'TUESDAY' THEN 2
                    WHEN 'WEDNESDAY' THEN 3
                    WHEN 'THURSDAY' THEN 4
                    WHEN 'FRIDAY' THEN 5
                    WHEN 'SATURDAY' THEN 6
                    WHEN 'SUNDAY' THEN 7
                    ELSE 8
                END, t.start_time ASC
                """);

        return jdbcTemplate.query(sql.toString(), rowMapper, params.toArray());
    }

    @Override
    public List<TimetableEntry> findUpcomingByBranchAndSemester(Long branchId, Long semesterId, int limit) {
        String sql = SELECT_BASE + """
                WHERE t.branch_id = ? AND t.semester_id = ?
                ORDER BY CASE t.day_of_week
                    WHEN 'MONDAY' THEN 1
                    WHEN 'TUESDAY' THEN 2
                    WHEN 'WEDNESDAY' THEN 3
                    WHEN 'THURSDAY' THEN 4
                    WHEN 'FRIDAY' THEN 5
                    WHEN 'SATURDAY' THEN 6
                    WHEN 'SUNDAY' THEN 7
                    ELSE 8
                END, t.start_time ASC
                LIMIT ?
                """;
        return jdbcTemplate.query(sql, rowMapper, branchId, semesterId, limit);
    }

    @Override
    public TimetableEntry save(TimetableEntry entry) {
        String sql = """
                INSERT INTO timetable (branch_id, semester_id, subject_id, day_of_week, lecture_date, start_time, end_time, classroom, faculty_name)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setLong(1, entry.getBranchId());
            ps.setLong(2, entry.getSemesterId());
            ps.setLong(3, entry.getSubjectId());
            ps.setString(4, entry.getDayOfWeek().name());

            if (entry.getLectureDate() != null) {
                ps.setDate(5, Date.valueOf(entry.getLectureDate()));
            } else {
                ps.setNull(5, Types.DATE);
            }

            ps.setTime(6, Time.valueOf(entry.getStartTime()));
            ps.setTime(7, Time.valueOf(entry.getEndTime()));
            ps.setString(8, entry.getClassroom().trim());

            if (entry.getFacultyName() != null && !entry.getFacultyName().isBlank()) {
                ps.setString(9, entry.getFacultyName().trim());
            } else {
                ps.setNull(9, Types.VARCHAR);
            }

            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            entry.setId(key.longValue());
        }

        return findById(entry.getId()).orElse(entry);
    }

    @Override
    public void update(TimetableEntry entry) {
        String sql = """
                UPDATE timetable
                SET branch_id = ?, semester_id = ?, subject_id = ?, day_of_week = ?,
                    lecture_date = ?, start_time = ?, end_time = ?, classroom = ?, faculty_name = ?
                WHERE id = ?
                """;
        jdbcTemplate.update(
                sql,
                entry.getBranchId(),
                entry.getSemesterId(),
                entry.getSubjectId(),
                entry.getDayOfWeek().name(),
                entry.getLectureDate() != null ? Date.valueOf(entry.getLectureDate()) : null,
                Time.valueOf(entry.getStartTime()),
                Time.valueOf(entry.getEndTime()),
                entry.getClassroom().trim(),
                entry.getFacultyName() != null ? entry.getFacultyName().trim() : null,
                entry.getId()
        );
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM timetable WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    @Override
    public long countTimetableEntries() {
        String sql = "SELECT COUNT(1) FROM timetable";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return Objects.requireNonNullElse(count, 0L);
    }
}
