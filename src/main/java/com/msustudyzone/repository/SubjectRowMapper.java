package com.msustudyzone.repository;

import com.msustudyzone.model.Subject;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Maps relational query result sets to Subject domain entities.
 */
public class SubjectRowMapper implements RowMapper<Subject> {

    @Override
    public Subject mapRow(ResultSet rs, int rowNum) throws SQLException {
        Subject subject = new Subject();
        subject.setId(rs.getLong("id"));
        subject.setName(rs.getString("name"));
        subject.setCode(rs.getString("code"));
        subject.setBranchId(rs.getLong("branch_id"));
        subject.setSemesterId(rs.getLong("semester_id"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            subject.setCreatedAt(ts.toLocalDateTime());
        }

        if (hasColumn(rs, "branch_name")) {
            subject.setBranchName(rs.getString("branch_name"));
        }

        if (hasColumn(rs, "semester_number")) {
            int semNum = rs.getInt("semester_number");
            if (!rs.wasNull()) {
                subject.setSemesterNumber(semNum);
            }
        }

        return subject;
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
