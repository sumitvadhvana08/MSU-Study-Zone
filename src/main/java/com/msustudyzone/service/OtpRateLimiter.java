package com.msustudyzone.service;

import com.msustudyzone.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe sliding-window rate limiter protecting OTP send/resend and verify endpoints
 * per email address and per client IP address.
 * Note: Stored in memory per backend instance.
 */
@Component
public class OtpRateLimiter {

    static final int MAX_SENDS_PER_EMAIL_PER_HOUR = 5;
    static final Duration EMAIL_SEND_WINDOW = Duration.ofHours(1);

    static final int MAX_SENDS_PER_IP_WINDOW = 15;
    static final Duration IP_SEND_WINDOW = Duration.ofMinutes(15);

    static final int MAX_VERIFIES_PER_IP_WINDOW = 25;
    static final Duration IP_VERIFY_WINDOW = Duration.ofMinutes(15);

    private final Clock clock;
    private final Map<String, Deque<Instant>> emailSendHistory = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> ipSendHistory = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> ipVerifyHistory = new ConcurrentHashMap<>();

    public OtpRateLimiter() {
        this(Clock.systemUTC());
    }

    public OtpRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void checkAndRecordSend(String email, String ip) {
        Instant now = clock.instant();
        String normEmail = email == null ? "" : email.trim().toLowerCase();
        String normIp = (ip == null || ip.isBlank()) ? "unknown" : ip.trim();

        // Check both limits BEFORE recording so a blocked request doesn't consume a slot in the other bucket
        if (countInWindow(emailSendHistory, normEmail, EMAIL_SEND_WINDOW, now) >= MAX_SENDS_PER_EMAIL_PER_HOUR) {
            throw new TooManyRequestsException(
                    "Too many verification code requests for this email. Please try again in an hour."
            );
        }
        if (countInWindow(ipSendHistory, normIp, IP_SEND_WINDOW, now) >= MAX_SENDS_PER_IP_WINDOW) {
            throw new TooManyRequestsException(
                    "Too many verification code requests from your network. Please wait a few minutes and try again."
            );
        }

        recordEvent(emailSendHistory, normEmail, EMAIL_SEND_WINDOW, now);
        recordEvent(ipSendHistory, normIp, IP_SEND_WINDOW, now);
    }

    public void checkAndRecordVerify(String ip) {
        Instant now = clock.instant();
        String normIp = (ip == null || ip.isBlank()) ? "unknown" : ip.trim();

        if (countInWindow(ipVerifyHistory, normIp, IP_VERIFY_WINDOW, now) >= MAX_VERIFIES_PER_IP_WINDOW) {
            throw new TooManyRequestsException(
                    "Too many verification attempts from your network. Please wait a few minutes and try again."
            );
        }
        recordEvent(ipVerifyHistory, normIp, IP_VERIFY_WINDOW, now);
    }

    private int countInWindow(Map<String, Deque<Instant>> store, String key, Duration window, Instant now) {
        Deque<Instant> events = store.get(key);
        if (events == null) {
            return 0;
        }
        Instant cutoff = now.minus(window);
        synchronized (events) {
            while (!events.isEmpty() && events.peekFirst().isBefore(cutoff)) {
                events.pollFirst();
            }
            int size = events.size();
            if (size == 0) {
                store.remove(key, events);
            }
            return size;
        }
    }

    private void recordEvent(Map<String, Deque<Instant>> store, String key, Duration window, Instant now) {
        Deque<Instant> events = store.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant cutoff = now.minus(window);
        synchronized (events) {
            while (!events.isEmpty() && events.peekFirst().isBefore(cutoff)) {
                events.pollFirst();
            }
            events.addLast(now);
        }
    }
}
