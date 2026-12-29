package com.msustudyzone.repository;

import com.msustudyzone.model.PendingRegistration;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * Spring JdbcTemplate implementation of PendingRegistrationRepository.
 * Uses UTC OffsetDateTime for TIMESTAMP WITH TIME ZONE consistency across JVMs and Supabase.
 */
@Repository
public class JdbcPendingRegistrationRepository implements PendingRegistrationRepository {

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<PendingRegistration> rowMapper = new PendingRegistrationRowMapper();

    public JdbcPendingRegistrationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT_BASE = """
            SELECT id, full_name, email, password_hash, branch_id, semester_id,
                   otp_hash, expires_at, attempts, resend_count, last_sent_at, created_ip, created_at
            FROM pending_registrations
            """;

    @Override
    public Optional<PendingRegistration> findByEmail(String email) {
        String sql = SELECT_BASE + " WHERE LOWER(email) = LOWER(?)";
        try {
            PendingRegistration record = jdbcTemplate.queryForObject(sql, rowMapper, email.trim().toLowerCase());
            return Optional.ofNullable(record);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    @Override
    public PendingRegistration upsert(PendingRegistration reg) {
        String sql = """
                INSERT INTO pending_registrations
                    (full_name, email, password_hash, branch_id, semester_id,
                     otp_hash, expires_at, attempts, resend_count, last_sent_at, created_ip)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (email) DO UPDATE SET
                    full_name = EXCLUDED.full_name,
                    password_hash = EXCLUDED.password_hash,
                    branch_id = EXCLUDED.branch_id,
                    semester_id = EXCLUDED.semester_id,
                    otp_hash = EXCLUDED.otp_hash,
                    expires_at = EXCLUDED.expires_at,
                    attempts = EXCLUDED.attempts,
                    resend_count = EXCLUDED.resend_count,
                    last_sent_at = EXCLUDED.last_sent_at,
                    created_ip = EXCLUDED.created_ip
                """;
        String normalizedEmail = reg.getEmail().trim().toLowerCase();
        jdbcTemplate.update(
                sql,
                reg.getFullName().trim(),
                normalizedEmail,
                reg.getPasswordHash(),
                reg.getBranchId(),
                reg.getSemesterId(),
                reg.getOtpHash(),
                toOffsetDateTime(reg.getExpiresAt()),
                reg.getAttempts(),
                reg.getResendCount(),
                toOffsetDateTime(reg.getLastSentAt()),
                reg.getCreatedIp()
        );
        return findByEmail(normalizedEmail).orElse(reg);
    }

    @Override
    public void updateOtp(String email, String otpHash, Instant expiresAt, int attempts, int resendCount, Instant lastSentAt) {
        String sql = """
                UPDATE pending_registrations
                SET otp_hash = ?, expires_at = ?, attempts = ?, resend_count = ?, last_sent_at = ?
                WHERE LOWER(email) = LOWER(?)
                """;
        jdbcTemplate.update(
                sql,
                otpHash,
                toOffsetDateTime(expiresAt),
                attempts,
                resendCount,
                toOffsetDateTime(lastSentAt),
                email.trim().toLowerCase()
        );
    }

    @Override
    public int incrementAttempts(String email) {
        String sql = """
                UPDATE pending_registrations
                SET attempts = attempts + 1
                WHERE LOWER(email) = LOWER(?)
                RETURNING attempts
                """;
        Integer updated = jdbcTemplate.queryForObject(sql, Integer.class, email.trim().toLowerCase());
        return updated != null ? updated : 0;
    }

    @Override
    public int deleteByEmail(String email) {
        String sql = "DELETE FROM pending_registrations WHERE LOWER(email) = LOWER(?)";
        return jdbcTemplate.update(sql, email.trim().toLowerCase());
    }

    @Override
    public void deleteExpired(Instant now) {
        String sql = "DELETE FROM pending_registrations WHERE expires_at < ?";
        jdbcTemplate.update(sql, toOffsetDateTime(now));
    }

    private static OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant != null ? OffsetDateTime.ofInstant(instant, ZoneOffset.UTC) : null;
    }

    private static Instant toInstant(ResultSet rs, String column) throws SQLException {
        OffsetDateTime odt = rs.getObject(column, OffsetDateTime.class);
        return odt != null ? odt.toInstant() : null;
    }

    private static class PendingRegistrationRowMapper implements RowMapper<PendingRegistration> {
        @Override
        public PendingRegistration mapRow(ResultSet rs, int rowNum) throws SQLException {
            PendingRegistration r = new PendingRegistration();
            r.setId(rs.getLong("id"));
            r.setFullName(rs.getString("full_name"));
            r.setEmail(rs.getString("email"));
            r.setPasswordHash(rs.getString("password_hash"));
            r.setBranchId(rs.getLong("branch_id"));
            r.setSemesterId(rs.getLong("semester_id"));
            r.setOtpHash(rs.getString("otp_hash"));
            r.setExpiresAt(toInstant(rs, "expires_at"));
            r.setAttempts(rs.getInt("attempts"));
            r.setResendCount(rs.getInt("resend_count"));
            r.setLastSentAt(toInstant(rs, "last_sent_at"));
            r.setCreatedIp(rs.getString("created_ip"));
            r.setCreatedAt(toInstant(rs, "created_at"));
            return r;
        }
    }
}
