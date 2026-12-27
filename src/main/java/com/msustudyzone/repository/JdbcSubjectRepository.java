package com.msustudyzone.repository;

import com.msustudyzone.model.Subject;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Spring JdbcTemplate implementation of SubjectRepository.
 */
@Repository
public class JdbcSubjectRepository implements SubjectRepository {

    private final JdbcTemplate jdbcTemplate;
    private final SubjectRowMapper rowMapper = new SubjectRowMapper();

    public JdbcSubjectRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_BASE = """
            SELECT sub.id, sub.name, sub.code, sub.branch_id, sub.semester_id, sub.created_at,
                   b.name AS branch_name, s.semester_number AS semester_number
            FROM subjects sub
            JOIN branches b ON sub.branch_id = b.id
            JOIN semesters s ON sub.semester_id = s.id
            """;

    @Override
    public Optional<Subject> findById(Long id) {
        String sql = SELECT_BASE + " WHERE sub.id = ?";
        try {
            Subject subject = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(subject);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<Subject> findAll(Long branchId, Long semesterId, String search) {
        StringBuilder sql = new StringBuilder(SELECT_BASE).append(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (branchId != null) {
            sql.append(" AND sub.branch_id = ? ");
            params.add(branchId);
        }

        if (semesterId != null) {
            sql.append(" AND sub.semester_id = ? ");
            params.add(semesterId);
        }

        if (search != null && !search.trim().isEmpty()) {
            sql.append(" AND (LOWER(sub.name) LIKE LOWER(?) OR LOWER(sub.code) LIKE LOWER(?)) ");
            String wildcard = "%" + search.trim() + "%";
            params.add(wildcard);
            params.add(wildcard);
        }

        sql.append(" ORDER BY b.name ASC, s.semester_number ASC, sub.code ASC ");
        return jdbcTemplate.query(sql.toString(), rowMapper, params.toArray());
    }

    @Override
    public List<Subject> findByBranchIdAndSemesterId(Long branchId, Long semesterId) {
        String sql = SELECT_BASE + " WHERE sub.branch_id = ? AND sub.semester_id = ? ORDER BY sub.code ASC";
        return jdbcTemplate.query(sql, rowMapper, branchId, semesterId);
    }

    @Override
    public boolean existsByBranchIdAndSemesterIdAndCode(Long branchId, Long semesterId, String code) {
        String sql = "SELECT COUNT(1) FROM subjects WHERE branch_id = ? AND semester_id = ? AND LOWER(code) = LOWER(?)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, branchId, semesterId, code.trim());
        return count != null && count > 0;
    }

    @Override
    public boolean existsByBranchIdAndSemesterIdAndCodeAndIdNot(Long branchId, Long semesterId, String code, Long id) {
        String sql = "SELECT COUNT(1) FROM subjects WHERE branch_id = ? AND semester_id = ? AND LOWER(code) = LOWER(?) AND id <> ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, branchId, semesterId, code.trim(), id);
        return count != null && count > 0;
    }

    @Override
    public Subject save(Subject subject) {
        String sql = "INSERT INTO subjects (name, code, branch_id, semester_id) VALUES (?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, subject.getName().trim());
            ps.setString(2, subject.getCode().trim().toUpperCase());
            ps.setLong(3, subject.getBranchId());
            ps.setLong(4, subject.getSemesterId());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            subject.setId(key.longValue());
        }

        return findById(subject.getId()).orElse(subject);
    }

    @Override
    public void update(Subject subject) {
        String sql = "UPDATE subjects SET name = ?, code = ?, branch_id = ?, semester_id = ? WHERE id = ?";
        jdbcTemplate.update(
                sql,
                subject.getName().trim(),
                subject.getCode().trim().toUpperCase(),
                subject.getBranchId(),
                subject.getSemesterId(),
                subject.getId()
        );
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM subjects WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    @Override
    public long countSubjects() {
        String sql = "SELECT COUNT(1) FROM subjects";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return Objects.requireNonNullElse(count, 0L);
    }
}
