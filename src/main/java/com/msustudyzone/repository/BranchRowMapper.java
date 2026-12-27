package com.msustudyzone.repository;

import com.msustudyzone.model.Branch;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Maps relational query result sets to Branch domain entities.
 */
public class BranchRowMapper implements RowMapper<Branch> {

    @Override
    public Branch mapRow(ResultSet rs, int rowNum) throws SQLException {
        Branch branch = new Branch();
        branch.setId(rs.getLong("id"));
        branch.setName(rs.getString("name"));
        branch.setDescription(rs.getString("description"));

        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) {
            branch.setCreatedAt(ts.toLocalDateTime());
        }
        return branch;
    }
}
