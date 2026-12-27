package com.msustudyzone.repository;

import com.msustudyzone.model.SyllabusUnit;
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
 * Spring JdbcTemplate implementation of SyllabusUnitRepository.
 */
@Repository
public class JdbcSyllabusUnitRepository implements SyllabusUnitRepository {

    private final JdbcTemplate jdbcTemplate;
    private final SyllabusUnitRowMapper rowMapper = new SyllabusUnitRowMapper();

    public JdbcSyllabusUnitRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_BASE = """
            SELECT u.id, u.subject_id, u.unit_number, u.unit_title, u.created_at,
                   sub.name AS subject_name, sub.code AS subject_code
            FROM syllabus_units u
            JOIN subjects sub ON u.subject_id = sub.id
            """;

    @Override
    public Optional<SyllabusUnit> findById(Long id) {
        String sql = SELECT_BASE + " WHERE u.id = ?";
        try {
            SyllabusUnit unit = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(unit);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<SyllabusUnit> findBySubjectId(Long subjectId) {
        String sql = SELECT_BASE + " WHERE u.subject_id = ? ORDER BY u.unit_number ASC";
        return jdbcTemplate.query(sql, rowMapper, subjectId);
    }

    @Override
    public boolean existsBySubjectIdAndUnitNumber(Long subjectId, Integer unitNumber) {
        String sql = "SELECT COUNT(1) FROM syllabus_units WHERE subject_id = ? AND unit_number = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, subjectId, unitNumber);
        return count != null && count > 0;
    }

    @Override
    public boolean existsBySubjectIdAndUnitNumberAndIdNot(Long subjectId, Integer unitNumber, Long id) {
        String sql = "SELECT COUNT(1) FROM syllabus_units WHERE subject_id = ? AND unit_number = ? AND id <> ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, subjectId, unitNumber, id);
        return count != null && count > 0;
    }

    @Override
    public SyllabusUnit save(SyllabusUnit unit) {
        String sql = "INSERT INTO syllabus_units (subject_id, unit_number, unit_title) VALUES (?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setLong(1, unit.getSubjectId());
            ps.setInt(2, unit.getUnitNumber());
            ps.setString(3, unit.getUnitTitle().trim());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            unit.setId(key.longValue());
        }

        return findById(unit.getId()).orElse(unit);
    }

    @Override
    public void update(SyllabusUnit unit) {
        String sql = "UPDATE syllabus_units SET subject_id = ?, unit_number = ?, unit_title = ? WHERE id = ?";
        jdbcTemplate.update(sql, unit.getSubjectId(), unit.getUnitNumber(), unit.getUnitTitle().trim(), unit.getId());
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM syllabus_units WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    @Override
    public long countUnits() {
        String sql = "SELECT COUNT(1) FROM syllabus_units";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return Objects.requireNonNullElse(count, 0L);
    }
}
