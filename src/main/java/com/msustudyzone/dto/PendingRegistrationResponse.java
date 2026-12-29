package com.msustudyzone.dto;

/**
 * Response returned after initiating or resending a registration verification OTP.
 * Never includes the OTP code or password hash.
 */
public record PendingRegistrationResponse(
        String email,
        int resendAfterSeconds,
        int expiresInSeconds
) {}
