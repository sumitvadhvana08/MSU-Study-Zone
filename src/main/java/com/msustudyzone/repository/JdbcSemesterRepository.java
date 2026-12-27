package com.msustudyzone.repository;

import com.msustudyzone.model.Semester;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Spring JdbcTemplate implementation of SemesterRepository.
 */
@Repository
public class JdbcSemesterRepository implements SemesterRepository {

    private final JdbcTemplate jdbcTemplate;
    private final SemesterRowMapper rowMapper = new SemesterRowMapper();

    public JdbcSemesterRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_BASE = """
            SELECT s.id, s.semester_number, s.branch_id, s.created_at,
                   b.name AS branch_name
            FROM semesters s
            JOIN branches b ON s.branch_id = b.id
            """;

    @Override
    public Optional<Semester> findById(Long id) {
        String sql = SELECT_BASE + " WHERE s.id = ?";
        try {
            Semester semester = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(semester);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<Semester> findByBranchId(Long branchId) {
        String sql = SELECT_BASE + " WHERE s.branch_id = ? ORDER BY s.semester_number ASC";
        return jdbcTemplate.query(sql, rowMapper, branchId);
    }

    @Override
    public boolean existsByBranchIdAndSemesterNumber(Long branchId, Integer semesterNumber) {
        String sql = "SELECT COUNT(1) FROM semesters WHERE branch_id = ? AND semester_number = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, branchId, semesterNumber);
        return count != null && count > 0;
    }

    @Override
    public boolean existsByBranchIdAndSemesterNumberAndIdNot(Long branchId, Integer semesterNumber, Long id) {
        String sql = "SELECT COUNT(1) FROM semesters WHERE branch_id = ? AND semester_number = ? AND id <> ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, branchId, semesterNumber, id);
        return count != null && count > 0;
    }

    @Override
    public Semester save(Semester semester) {
        String sql = "INSERT INTO semesters (semester_number, branch_id) VALUES (?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setInt(1, semester.getSemesterNumber());
            ps.setLong(2, semester.getBranchId());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            semester.setId(key.longValue());
        }

        return findById(semester.getId()).orElse(semester);
    }

    @Override
    public void update(Semester semester) {
        String sql = "UPDATE semesters SET semester_number = ?, branch_id = ? WHERE id = ?";
        jdbcTemplate.update(sql, semester.getSemesterNumber(), semester.getBranchId(), semester.getId());
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM semesters WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    @Override
    public long countSemesters() {
        String sql = "SELECT COUNT(1) FROM semesters";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return Objects.requireNonNullElse(count, 0L);
    }
}
