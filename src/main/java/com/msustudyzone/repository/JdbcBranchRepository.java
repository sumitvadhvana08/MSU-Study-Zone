package com.msustudyzone.repository;

import com.msustudyzone.model.Branch;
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
 * Spring JdbcTemplate implementation of BranchRepository.
 */
@Repository
public class JdbcBranchRepository implements BranchRepository {

    private final JdbcTemplate jdbcTemplate;
    private final BranchRowMapper rowMapper = new BranchRowMapper();

    public JdbcBranchRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Branch> findById(Long id) {
        String sql = "SELECT id, name, description, created_at FROM branches WHERE id = ?";
        try {
            Branch branch = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(branch);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<Branch> findByName(String name) {
        String sql = "SELECT id, name, description, created_at FROM branches WHERE LOWER(name) = LOWER(?)";
        try {
            Branch branch = jdbcTemplate.queryForObject(sql, rowMapper, name.trim());
            return Optional.ofNullable(branch);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public boolean existsByName(String name) {
        String sql = "SELECT COUNT(1) FROM branches WHERE LOWER(name) = LOWER(?)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, name.trim());
        return count != null && count > 0;
    }

    @Override
    public boolean existsByNameAndIdNot(String name, Long id) {
        String sql = "SELECT COUNT(1) FROM branches WHERE LOWER(name) = LOWER(?) AND id <> ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, name.trim(), id);
        return count != null && count > 0;
    }

    @Override
    public List<Branch> findAll() {
        String sql = "SELECT id, name, description, created_at FROM branches ORDER BY name ASC";
        return jdbcTemplate.query(sql, rowMapper);
    }

    @Override
    public Branch save(Branch branch) {
        String sql = "INSERT INTO branches (name, description) VALUES (?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, branch.getName().trim());
            ps.setString(2, branch.getDescription());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            branch.setId(key.longValue());
        }

        return findById(branch.getId()).orElse(branch);
    }

    @Override
    public void update(Branch branch) {
        String sql = "UPDATE branches SET name = ?, description = ? WHERE id = ?";
        jdbcTemplate.update(sql, branch.getName().trim(), branch.getDescription(), branch.getId());
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM branches WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    @Override
    public long countBranches() {
        String sql = "SELECT COUNT(1) FROM branches";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return Objects.requireNonNullElse(count, 0L);
    }
}
