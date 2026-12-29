package com.msustudyzone.repository;

import com.msustudyzone.model.PendingRegistration;

import java.time.Instant;
import java.util.Optional;

/**
 * Data access interface for pending student registrations awaiting email OTP verification.
 */
public interface PendingRegistrationRepository {

    Optional<PendingRegistration> findByEmail(String email);

    PendingRegistration upsert(PendingRegistration registration);

    void updateOtp(String email, String otpHash, Instant expiresAt, int attempts, int resendCount, Instant lastSentAt);

    int incrementAttempts(String email);

    int deleteByEmail(String email);

    void deleteExpired(Instant now);
}
