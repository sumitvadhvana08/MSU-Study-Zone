package com.msustudyzone.repository;

import com.msustudyzone.model.StudyMaterial;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Maps relational query result sets to StudyMaterial domain entities.
 */
public class StudyMaterialRowMapper implements RowMapper<StudyMaterial> {

    @Override
    public StudyMaterial mapRow(ResultSet rs, int rowNum) throws SQLException {
        StudyMaterial m = new StudyMaterial();
        m.setId(rs.getLong("id"));
        m.setTitle(rs.getString("title"));
        m.setDescription(rs.getString("description"));
        m.setSubjectId(rs.getLong("subject_id"));
        m.setFileName(rs.getString("file_name"));
        m.setStoredFilePath(rs.getString("stored_file_path"));
        m.setFileSize(rs.getLong("file_size"));
        m.setUploadedBy(rs.getLong("uploaded_by"));

        if (hasColumn(rs, "material_type")) {
            String type = rs.getString("material_type");
            m.setMaterialType(type != null ? type : "FACULTY_MATERIAL");
        } else {
            m.setMaterialType("FACULTY_MATERIAL");
        }

        Timestamp ts = rs.getTimestamp("uploaded_at");
        if (ts != null) {
            m.setUploadedAt(ts.toLocalDateTime());
        }

        if (hasColumn(rs, "subject_name")) {
            m.setSubjectName(rs.getString("subject_name"));
        }
        if (hasColumn(rs, "subject_code")) {
            m.setSubjectCode(rs.getString("subject_code"));
        }
        if (hasColumn(rs, "branch_id")) {
            m.setBranchId(rs.getLong("branch_id"));
        }
        if (hasColumn(rs, "branch_name")) {
            m.setBranchName(rs.getString("branch_name"));
        }
        if (hasColumn(rs, "semester_id")) {
            m.setSemesterId(rs.getLong("semester_id"));
        }
        if (hasColumn(rs, "semester_number")) {
            m.setSemesterNumber(rs.getInt("semester_number"));
        }
        if (hasColumn(rs, "uploader_name")) {
            m.setUploaderName(rs.getString("uploader_name"));
        }

        return m;
    }

    private boolean hasColumn(ResultSet rs, String columnName) {
        try {
            rs.findColumn(columnName);
            return true;
        } catch (SQLException ignored) {
            return false;
        }
    }
}
