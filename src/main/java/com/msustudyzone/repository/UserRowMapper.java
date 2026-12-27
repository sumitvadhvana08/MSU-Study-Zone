package com.msustudyzone.repository;

import com.msustudyzone.model.Role;
import com.msustudyzone.model.User;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Maps relational query result sets to User domain entities.
 */
public class UserRowMapper implements RowMapper<User> {

    @Override
    public User mapRow(ResultSet rs, int rowNum) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(Role.valueOf(rs.getString("role")));

        long branchId = rs.getLong("branch_id");
        if (!rs.wasNull()) {
            user.setBranchId(branchId);
        }

        long semesterId = rs.getLong("semester_id");
        if (!rs.wasNull()) {
            user.setSemesterId(semesterId);
        }

        user.setActive(rs.getBoolean("active"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            user.setCreatedAt(ts.toLocalDateTime());
        }

        // Check if joined branch_name exists in projection
        if (hasColumn(rs, "branch_name")) {
            user.setBranchName(rs.getString("branch_name"));
        }

        // Check if joined semester_number exists in projection
        if (hasColumn(rs, "semester_number")) {
            int semNum = rs.getInt("semester_number");
            if (!rs.wasNull()) {
                user.setSemesterNumber(semNum);
            }
        }

        if (hasColumn(rs, "google_id")) {
            user.setGoogleId(rs.getString("google_id"));
        }
        if (hasColumn(rs, "picture_url")) {
            user.setPictureUrl(rs.getString("picture_url"));
        }
        if (hasColumn(rs, "auth_provider")) {
            String provider = rs.getString("auth_provider");
            user.setAuthProvider(provider != null ? provider : "LOCAL");
        }

        return user;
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
