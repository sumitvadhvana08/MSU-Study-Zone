package com.msustudyzone.repository;

import com.msustudyzone.model.SyllabusUnit;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Maps relational query result sets to SyllabusUnit domain entities.
 */
public class SyllabusUnitRowMapper implements RowMapper<SyllabusUnit> {

    @Override
    public SyllabusUnit mapRow(ResultSet rs, int rowNum) throws SQLException {
        SyllabusUnit unit = new SyllabusUnit();
        unit.setId(rs.getLong("id"));
        unit.setSubjectId(rs.getLong("subject_id"));
        unit.setUnitNumber(rs.getInt("unit_number"));
        unit.setUnitTitle(rs.getString("unit_title"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            unit.setCreatedAt(ts.toLocalDateTime());
        }

        if (hasColumn(rs, "subject_name")) {
            unit.setSubjectName(rs.getString("subject_name"));
        }
        if (hasColumn(rs, "subject_code")) {
            unit.setSubjectCode(rs.getString("subject_code"));
        }

        return unit;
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
