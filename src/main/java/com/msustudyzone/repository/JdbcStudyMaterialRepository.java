package com.msustudyzone.repository;

import com.msustudyzone.model.StudyMaterial;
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
 * Spring JdbcTemplate implementation of StudyMaterialRepository.
 */
@Repository
public class JdbcStudyMaterialRepository implements StudyMaterialRepository {

    private final JdbcTemplate jdbcTemplate;
    private final StudyMaterialRowMapper rowMapper = new StudyMaterialRowMapper();

    public JdbcStudyMaterialRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_BASE = """
            SELECT sm.id, sm.title, sm.description, sm.subject_id, sm.material_type, sm.file_name,
                   sm.stored_file_path, sm.file_size, sm.uploaded_by, sm.uploaded_at,
                   sub.name AS subject_name, sub.code AS subject_code,
                   sub.branch_id AS branch_id, b.name AS branch_name,
                   sub.semester_id AS semester_id, s.semester_number AS semester_number,
                   u.full_name AS uploader_name
            FROM study_materials sm
            JOIN subjects sub ON sm.subject_id = sub.id
            JOIN branches b ON sub.branch_id = b.id
            JOIN semesters s ON sub.semester_id = s.id
            JOIN users u ON sm.uploaded_by = u.id
            """;

    @Override
    public Optional<StudyMaterial> findById(Long id) {
        String sql = SELECT_BASE + " WHERE sm.id = ?";
        try {
            StudyMaterial material = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(material);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<StudyMaterial> findAll(Long branchId, Long semesterId, Long subjectId, String search, String materialType) {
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

        if (subjectId != null) {
            sql.append(" AND sm.subject_id = ? ");
            params.add(subjectId);
        }

        if (materialType != null && !materialType.trim().isEmpty()) {
            sql.append(" AND sm.material_type = ? ");
            params.add(materialType.trim());
        }

        if (search != null && !search.trim().isEmpty()) {
            sql.append(" AND (LOWER(sm.title) LIKE LOWER(?) OR LOWER(sm.description) LIKE LOWER(?)) ");
            String wildcard = "%" + search.trim() + "%";
            params.add(wildcard);
            params.add(wildcard);
        }

        sql.append(" ORDER BY sm.uploaded_at DESC ");
        return jdbcTemplate.query(sql.toString(), rowMapper, params.toArray());
    }

    @Override
    public List<StudyMaterial> findRecent(int limit) {
        String sql = SELECT_BASE + " ORDER BY sm.uploaded_at DESC LIMIT ?";
        return jdbcTemplate.query(sql, rowMapper, limit);
    }

    @Override
    public List<StudyMaterial> findRecentByBranchAndSemester(Long branchId, Long semesterId, int limit) {
        String sql = SELECT_BASE + """
                WHERE sub.branch_id = ? AND sub.semester_id = ?
                ORDER BY sm.uploaded_at DESC
                LIMIT ?
                """;
        return jdbcTemplate.query(sql, rowMapper, branchId, semesterId, limit);
    }

    @Override
    public StudyMaterial save(StudyMaterial material) {
        String sql = """
                INSERT INTO study_materials (title, description, subject_id, file_name, stored_file_path, file_size, uploaded_by, material_type)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, material.getTitle().trim());
            ps.setString(2, material.getDescription());
            ps.setLong(3, material.getSubjectId());
            ps.setString(4, material.getFileName());
            ps.setString(5, material.getStoredFilePath());
            ps.setLong(6, material.getFileSize());
            ps.setLong(7, material.getUploadedBy());
            ps.setString(8, material.getMaterialType() != null ? material.getMaterialType() : "FACULTY_MATERIAL");
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            material.setId(key.longValue());
        }

        return findById(material.getId()).orElse(material);
    }

    @Override
    public void updateMetadata(Long id, String title, String description, Long subjectId, String materialType) {
        String sql = "UPDATE study_materials SET title = ?, description = ?, subject_id = ?, material_type = COALESCE(CAST(? AS VARCHAR), material_type) WHERE id = ?";
        jdbcTemplate.update(sql, title.trim(), description, subjectId, materialType, id);
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM study_materials WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    @Override
    public long countMaterials() {
        String sql = "SELECT COUNT(1) FROM study_materials";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return Objects.requireNonNullElse(count, 0L);
    }
}
