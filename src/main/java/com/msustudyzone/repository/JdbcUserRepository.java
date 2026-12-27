package com.msustudyzone.repository;

import com.msustudyzone.model.Role;
import com.msustudyzone.model.User;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Types;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Spring JdbcTemplate implementation of UserRepository.
 * Uses parameterized SQL queries and row mapping.
 */
@Repository
public class JdbcUserRepository implements UserRepository {

    private final JdbcTemplate jdbcTemplate;
    private final UserRowMapper rowMapper = new UserRowMapper();

    public JdbcUserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_BASE = """
            SELECT u.id, u.full_name, u.email, u.password_hash, u.role,
                   u.branch_id, u.semester_id, u.active, u.created_at,
                   u.google_id, u.picture_url, u.auth_provider,
                   b.name AS branch_name, s.semester_number AS semester_number
            FROM users u
            LEFT JOIN branches b ON u.branch_id = b.id
            LEFT JOIN semesters s ON u.semester_id = s.id
            """;

    @Override
    public Optional<User> findById(Long id) {
        String sql = SELECT_BASE + " WHERE u.id = ?";
        try {
            User user = jdbcTemplate.queryForObject(sql, rowMapper, id);
            return Optional.ofNullable(user);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<User> findByEmail(String email) {
        String sql = SELECT_BASE + " WHERE LOWER(u.email) = LOWER(?)";
        try {
            User user = jdbcTemplate.queryForObject(sql, rowMapper, email.trim());
            return Optional.ofNullable(user);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<User> findByGoogleId(String googleId) {
        String sql = SELECT_BASE + " WHERE u.google_id = ?";
        try {
            User user = jdbcTemplate.queryForObject(sql, rowMapper, googleId.trim());
            return Optional.ofNullable(user);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public boolean existsByEmail(String email) {
        String sql = "SELECT COUNT(1) FROM users WHERE LOWER(email) = LOWER(?)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, email.trim());
        return count != null && count > 0;
    }

    @Override
    public User save(User user) {
        String sql = """
                INSERT INTO users (full_name, email, password_hash, role, branch_id, semester_id, active, google_id, picture_url, auth_provider)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, user.getFullName().trim());
            ps.setString(2, user.getEmail().trim().toLowerCase());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());

            if (user.getBranchId() != null) {
                ps.setLong(5, user.getBranchId());
            } else {
                ps.setNull(5, Types.BIGINT);
            }

            if (user.getSemesterId() != null) {
                ps.setLong(6, user.getSemesterId());
            } else {
                ps.setNull(6, Types.BIGINT);
            }

            ps.setBoolean(7, user.isActive());
            ps.setString(8, user.getGoogleId());
            ps.setString(9, user.getPictureUrl());
            ps.setString(10, user.getAuthProvider() != null ? user.getAuthProvider() : "LOCAL");
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key != null) {
            user.setId(key.longValue());
        }

        return findById(user.getId()).orElse(user);
    }

    @Override
    public void updateGoogleDetails(Long userId, String googleId, String pictureUrl, String authProvider) {
        String sql = """
                UPDATE users
                SET google_id = COALESCE(CAST(? AS VARCHAR), google_id),
                    picture_url = COALESCE(CAST(? AS VARCHAR), picture_url),
                    auth_provider = ?
                WHERE id = ?
                """;
        jdbcTemplate.update(sql, googleId, pictureUrl, authProvider, userId);
    }

    @Override
    public void updateProfile(Long userId, String fullName, Long branchId, Long semesterId) {
        String sql = """
                UPDATE users
                SET full_name = ?, branch_id = ?, semester_id = ?
                WHERE id = ?
                """;
        jdbcTemplate.update(sql, fullName.trim(), branchId, semesterId, userId);
    }

    @Override
    public void updatePassword(Long userId, String passwordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        jdbcTemplate.update(sql, passwordHash, userId);
    }

    @Override
    public void updateActiveStatus(Long userId, boolean active) {
        String sql = "UPDATE users SET active = ? WHERE id = ?";
        jdbcTemplate.update(sql, active, userId);
    }

    @Override
    public List<User> findAllStudents(String search) {
        if (search != null && !search.trim().isEmpty()) {
            String wildcard = "%" + search.trim() + "%";
            String sql = SELECT_BASE + """
                    WHERE u.role = 'STUDENT'
                      AND (LOWER(u.full_name) LIKE LOWER(?) OR LOWER(u.email) LIKE LOWER(?))
                    ORDER BY u.id DESC
                    """;
            return jdbcTemplate.query(sql, rowMapper, wildcard, wildcard);
        }

        String sql = SELECT_BASE + " WHERE u.role = 'STUDENT' ORDER BY u.id DESC";
        return jdbcTemplate.query(sql, rowMapper);
    }

    @Override
    public List<User> findRecentStudents(int limit) {
        String sql = SELECT_BASE + " WHERE u.role = 'STUDENT' ORDER BY u.created_at DESC, u.id DESC LIMIT ?";
        return jdbcTemplate.query(sql, rowMapper, limit);
    }

    @Override
    public long countStudents() {
        String sql = "SELECT COUNT(1) FROM users WHERE role = 'STUDENT'";
        Long count = jdbcTemplate.queryForObject(sql, Long.class);
        return Objects.requireNonNullElse(count, 0L);
    }
}
