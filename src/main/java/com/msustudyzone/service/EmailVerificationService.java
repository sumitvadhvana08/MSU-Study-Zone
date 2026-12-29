package com.msustudyzone.service;

import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles SMTP-based 6-digit email OTP verification for student registration.
 * Stores only SHA-256 hashes in memory with expiry, resend cooldown, and attempt limits.
 */
@Service
public class EmailVerificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);

    private static final Duration OTP_TTL = Duration.ofMinutes(10);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String fromAddress;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<String, OtpRecord> pendingOtps = new ConcurrentHashMap<>();

    public EmailVerificationService(
            UserRepository userRepository,
            @Autowired(required = false) JavaMailSender mailSender,
            @Value("${app.mail.enabled:false}") boolean enabled,
            @Value("${app.mail.from:}") String fromAddress) {
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.fromAddress = fromAddress != null ? fromAddress.trim() : "";
    }

    public boolean isOtpRequired() {
        return enabled;
    }

    public void sendRegistrationOtp(String rawEmail) {
        if (!enabled) {
            throw new BadRequestException("Email verification is not enabled on this server.");
        }
        if (mailSender == null) {
            throw new IllegalStateException("SMTP mail sender is not configured.");
        }

        String email = normalizeEmail(rawEmail);
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("An account with email " + email + " already exists.");
        }

        Instant now = Instant.now();
        cleanupExpired(now);

        OtpRecord existing = pendingOtps.get(email);
        if (existing != null && Duration.between(existing.sentAt(), now).compareTo(RESEND_COOLDOWN) < 0) {
            long waitSeconds = RESEND_COOLDOWN.minus(Duration.between(existing.sentAt(), now)).toSeconds();
            throw new BadRequestException(
                    "Please wait " + Math.max(1, waitSeconds) + " seconds before requesting another code."
            );
        }

        String otp = String.format("%06d", secureRandom.nextInt(1_000_000));
        OtpRecord record = new OtpRecord(sha256(email + ":" + otp), now, now.plus(OTP_TTL), 0);
        pendingOtps.put(email, record);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (!fromAddress.isEmpty()) {
                message.setFrom(fromAddress);
            }
            message.setTo(email);
            message.setSubject("MSU Study Zone - Email Verification Code");
            message.setText(
                    "Your verification code for MSU Study Zone is: " + otp + "\n\n"
                    + "This code will expire in 10 minutes. "
                    + "If you did not request this code, you can ignore this email."
            );
            mailSender.send(message);
            log.info("Sent registration verification OTP to {}", email);
        } catch (MailException ex) {
            pendingOtps.remove(email);
            log.error("Failed to send verification email to {}: {}", email, ex.getMessage());
            throw new IllegalStateException("Could not send verification email. Please check SMTP configuration.", ex);
        }
    }

    public void verifyAndConsumeOtp(String rawEmail, String rawOtp) {
        if (!enabled) {
            return;
        }

        String email = normalizeEmail(rawEmail);
        if (rawOtp == null || !rawOtp.trim().matches("\\d{6}")) {
            throw new BadRequestException("Please enter the 6-digit verification code sent to your email.");
        }

        Instant now = Instant.now();
        cleanupExpired(now);

        OtpRecord record = pendingOtps.get(email);
        if (record == null) {
            throw new BadRequestException("No active verification code found. Please request a new code.");
        }

        if (now.isAfter(record.expiresAt())) {
            pendingOtps.remove(email);
            throw new BadRequestException("Verification code has expired. Please request a new code.");
        }

        if (record.attempts() >= MAX_ATTEMPTS) {
            pendingOtps.remove(email);
            throw new BadRequestException("Too many incorrect attempts. Please request a new verification code.");
        }

        String expected = record.hash();
        String actual = sha256(email + ":" + rawOtp.trim());
        boolean matched = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );

        if (!matched) {
            int nextAttempts = record.attempts() + 1;
            if (nextAttempts >= MAX_ATTEMPTS) {
                pendingOtps.remove(email);
                throw new BadRequestException("Too many incorrect attempts. Please request a new verification code.");
            }
            pendingOtps.put(email, new OtpRecord(record.hash(), record.sentAt(), record.expiresAt(), nextAttempts));
            throw new BadRequestException("Invalid verification code.");
        }

        pendingOtps.remove(email);
    }

    private void cleanupExpired(Instant now) {
        pendingOtps.entrySet().removeIf(entry -> now.isAfter(entry.getValue().expiresAt()));
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private static String sha256(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    private record OtpRecord(String hash, Instant sentAt, Instant expiresAt, int attempts) {}
}
