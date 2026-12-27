package com.msustudyzone.repository;

import com.msustudyzone.model.Semester;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Maps relational query result sets to Semester domain entities.
 */
public class SemesterRowMapper implements RowMapper<Semester> {

    @Override
    public Semester mapRow(ResultSet rs, int rowNum) throws SQLException {
        Semester semester = new Semester();
        semester.setId(rs.getLong("id"));
        semester.setSemesterNumber(rs.getInt("semester_number"));
        semester.setBranchId(rs.getLong("branch_id"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            semester.setCreatedAt(ts.toLocalDateTime());
        }

        if (hasColumn(rs, "branch_name")) {
            semester.setBranchName(rs.getString("branch_name"));
        }

        return semester;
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
