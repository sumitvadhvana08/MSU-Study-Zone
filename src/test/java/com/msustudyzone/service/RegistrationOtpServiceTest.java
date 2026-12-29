package com.msustudyzone.service;

import com.msustudyzone.dto.PendingRegistrationResponse;
import com.msustudyzone.dto.RegisterRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.dto.VerifyOtpRequest;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.MailDeliveryException;
import com.msustudyzone.exception.TooManyRequestsException;
import com.msustudyzone.model.Branch;
import com.msustudyzone.model.PendingRegistration;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.Semester;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.PendingRegistrationRepository;
import com.msustudyzone.repository.SemesterRepository;
import com.msustudyzone.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests RegistrationOtpService using a fake JavaMailSender and an in-memory pending repository.
 * Covers: correct OTP, wrong OTP & 5-attempt lockout, expired OTP, reused OTP,
 * resend 60s cooldown, per-email & per-IP rate limits, duplicate email, and mail failure rollback.
 */
class RegistrationOtpServiceTest {

    private MutableClock clock;
    private InMemoryPendingRepo pendingRepo;
    private UserRepository userRepo;
    private BranchRepository branchRepo;
    private SemesterRepository semesterRepo;
    private PasswordEncoder passwordEncoder;
    private OtpRateLimiter rateLimiter;
    private FakeMailSender fakeMailSender;
    private RegistrationOtpService service;
    private List<User> savedUsers;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-29T10:00:00Z"));
        pendingRepo = new InMemoryPendingRepo();
        userRepo = mock(UserRepository.class);
        branchRepo = mock(BranchRepository.class);
        semesterRepo = mock(SemesterRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(4);
        rateLimiter = new OtpRateLimiter(clock);
        fakeMailSender = new FakeMailSender();
        savedUsers = new ArrayList<>();

        Branch branch = new Branch();
        branch.setId(1L);
        branch.setName("Computer Science & Engineering");

        Semester sem = new Semester();
        sem.setId(1L);
        sem.setBranchId(1L);
        sem.setSemesterNumber(3);

        when(branchRepo.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepo.findById(1L)).thenReturn(Optional.of(sem));
        when(userRepo.existsByEmail(any())).thenAnswer(inv -> {
            String email = inv.getArgument(0);
            return savedUsers.stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(email));
        });
        when(userRepo.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId((long) (savedUsers.size() + 1));
            savedUsers.add(u);
            return u;
        });

        service = new RegistrationOtpService(
                pendingRepo,
                userRepo,
                branchRepo,
                semesterRepo,
                passwordEncoder,
                rateLimiter,
                fakeMailSender,
                "noreply@msu.ac.in",
                clock
        );
    }

    @Test
    void correctOtpCreatesUserWithHashedPasswordAndCannotBeReused() {
        RegisterRequest req = new RegisterRequest("Alice Patel", "alice@msu.ac.in", "StrongPass1", 1L, 1L);
        PendingRegistrationResponse pendingRes = service.startRegistration(req, "10.0.0.1");

        assertEquals("alice@msu.ac.in", pendingRes.email());
        assertEquals(60, pendingRes.resendAfterSeconds());
        assertEquals(600, pendingRes.expiresInSeconds());
        assertEquals(0, savedUsers.size(), "User must NOT be created before OTP verification");

        PendingRegistration stored = pendingRepo.findByEmail("alice@msu.ac.in").orElseThrow();
        assertNotEquals("StrongPass1", stored.getPasswordHash());
        assertTrue(passwordEncoder.matches("StrongPass1", stored.getPasswordHash()));

        String otp = extractOtp(fakeMailSender.lastMessage());
        assertNotEquals(otp, stored.getOtpHash());
        assertTrue(passwordEncoder.matches(otp, stored.getOtpHash()));

        UserResponse created = service.verifyOtpAndCreateUser(new VerifyOtpRequest("alice@msu.ac.in", otp), "10.0.0.1");
        assertEquals(Role.STUDENT, created.role());
        assertEquals("alice@msu.ac.in", created.email());
        assertEquals(1, savedUsers.size());
        assertFalse(pendingRepo.findByEmail("alice@msu.ac.in").isPresent());

        // Reused OTP must fail
        assertThrows(BadRequestException.class, () ->
                service.verifyOtpAndCreateUser(new VerifyOtpRequest("alice@msu.ac.in", otp), "10.0.0.1")
        );
    }

    @Test
    void wrongOtpIncrementsAttemptsAndLocksOutAfterFiveAttempts() {
        service.startRegistration(
                new RegisterRequest("Bob", "bob@msu.ac.in", "StrongPass1", 1L, 1L),
                "10.0.0.2"
        );
        String realOtp = extractOtp(fakeMailSender.lastMessage());
        String wrongOtp = realOtp.equals("000000") ? "111111" : "000000";

        for (int i = 1; i <= 4; i++) {
            BadRequestException ex = assertThrows(BadRequestException.class, () ->
                    service.verifyOtpAndCreateUser(new VerifyOtpRequest("bob@msu.ac.in", wrongOtp), "10.0.0.2")
            );
            assertTrue(ex.getMessage().contains("remaining"));
            assertEquals(i, pendingRepo.findByEmail("bob@msu.ac.in").orElseThrow().getAttempts());
        }

        // 5th wrong attempt deletes the pending row
        BadRequestException fifth = assertThrows(BadRequestException.class, () ->
                service.verifyOtpAndCreateUser(new VerifyOtpRequest("bob@msu.ac.in", wrongOtp), "10.0.0.2")
        );
        assertTrue(fifth.getMessage().contains("Too many incorrect attempts"));
        assertTrue(pendingRepo.findByEmail("bob@msu.ac.in").isEmpty());
        assertEquals(0, savedUsers.size());

        // Even the real OTP now fails because the pending row was deleted
        assertThrows(BadRequestException.class, () ->
                service.verifyOtpAndCreateUser(new VerifyOtpRequest("bob@msu.ac.in", realOtp), "10.0.0.2")
        );
    }

    @Test
    void expiredOtpIsRejectedAndCleanedUp() {
        service.startRegistration(
                new RegisterRequest("Carol", "carol@msu.ac.in", "StrongPass1", 1L, 1L),
                "10.0.0.3"
        );
        String otp = extractOtp(fakeMailSender.lastMessage());

        clock.advance(Duration.ofMinutes(10).plusSeconds(1));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                service.verifyOtpAndCreateUser(new VerifyOtpRequest("carol@msu.ac.in", otp), "10.0.0.3")
        );
        assertTrue(ex.getMessage().toLowerCase().contains("expired"));
        assertTrue(pendingRepo.findByEmail("carol@msu.ac.in").isEmpty());
        assertEquals(0, savedUsers.size());
    }

    @Test
    void resendEnforcesCooldownAndEmailHourlyLimit() {
        service.startRegistration(
                new RegisterRequest("Dave", "dave@msu.ac.in", "StrongPass1", 1L, 1L),
                "10.0.0.4"
        );

        // Immediate resend within 60 seconds is rejected
        assertThrows(TooManyRequestsException.class, () ->
                service.resendOtp("dave@msu.ac.in", "10.0.0.4")
        );

        // Resend after 60s succeeds (sends 2..5 in the same hour)
        for (int i = 2; i <= 5; i++) {
            clock.advance(Duration.ofSeconds(61));
            service.resendOtp("dave@msu.ac.in", "10.0.0.4");
            assertEquals(i, fakeMailSender.sentMessages.size());
        }

        // 6th send within an hour is rejected by per-email limit
        clock.advance(Duration.ofSeconds(61));
        assertThrows(TooManyRequestsException.class, () ->
                service.resendOtp("dave@msu.ac.in", "10.0.0.4")
        );
    }

    @Test
    void ipRateLimitBlocksExcessiveOtpRequestsFromSameIp() {
        for (int i = 1; i <= 15; i++) {
            service.startRegistration(
                    new RegisterRequest("Student " + i, "s" + i + "@msu.ac.in", "StrongPass1", 1L, 1L),
                    "203.0.113.10"
            );
        }

        assertThrows(TooManyRequestsException.class, () ->
                service.startRegistration(
                        new RegisterRequest("Student 16", "s16@msu.ac.in", "StrongPass1", 1L, 1L),
                        "203.0.113.10"
                )
        );
    }

    @Test
    void duplicateEmailIsRejectedWithoutSendingOtp() {
        User existing = new User();
        existing.setId(99L);
        existing.setEmail("existing@msu.ac.in");
        savedUsers.add(existing);

        assertThrows(BadRequestException.class, () ->
                service.startRegistration(
                        new RegisterRequest("Existing", "existing@msu.ac.in", "StrongPass1", 1L, 1L),
                        "10.0.0.5"
                )
        );
        assertEquals(0, fakeMailSender.sentMessages.size());
    }

    @Test
    void mailFailureThrowsClearErrorAndRemovesNewPendingRow() {
        fakeMailSender.shouldFail = true;

        assertThrows(MailDeliveryException.class, () ->
                service.startRegistration(
                        new RegisterRequest("Eve", "eve@msu.ac.in", "StrongPass1", 1L, 1L),
                        "10.0.0.6"
                )
        );
        assertTrue(pendingRepo.findByEmail("eve@msu.ac.in").isEmpty());
        assertEquals(0, savedUsers.size());
    }

    private static String extractOtp(SimpleMailMessage message) {
        Matcher matcher = Pattern.compile("\\b(\\d{6})\\b").matcher(message.getText());
        assertTrue(matcher.find(), "Verification email must contain a 6-digit OTP");
        return matcher.group(1);
    }

    private static class FakeMailSender extends JavaMailSenderImpl {
        final List<SimpleMailMessage> sentMessages = new ArrayList<>();
        boolean shouldFail = false;

        @Override
        public void send(SimpleMailMessage simpleMessage) {
            if (shouldFail) {
                throw new MailSendException("Simulated SMTP outage");
            }
            sentMessages.add(simpleMessage);
        }

        SimpleMailMessage lastMessage() {
            return sentMessages.get(sentMessages.size() - 1);
        }
    }

    private static class InMemoryPendingRepo implements PendingRegistrationRepository {
        private final Map<String, PendingRegistration> store = new HashMap<>();

        @Override
        public Optional<PendingRegistration> findByEmail(String email) {
            return Optional.ofNullable(store.get(email.toLowerCase())).map(this::copy);
        }

        @Override
        public PendingRegistration upsert(PendingRegistration reg) {
            PendingRegistration c = copy(reg);
            c.setEmail(reg.getEmail().toLowerCase());
            store.put(c.getEmail(), c);
            return copy(c);
        }

        @Override
        public void updateOtp(String email, String otpHash, Instant expiresAt, int attempts, int resendCount, Instant lastSentAt) {
            PendingRegistration r = store.get(email.toLowerCase());
            if (r != null) {
                r.setOtpHash(otpHash);
                r.setExpiresAt(expiresAt);
                r.setAttempts(attempts);
                r.setResendCount(resendCount);
                r.setLastSentAt(lastSentAt);
            }
        }

        @Override
        public int incrementAttempts(String email) {
            PendingRegistration r = store.get(email.toLowerCase());
            if (r == null) return 0;
            r.setAttempts(r.getAttempts() + 1);
            return r.getAttempts();
        }

        @Override
        public int deleteByEmail(String email) {
            return store.remove(email.toLowerCase()) != null ? 1 : 0;
        }

        @Override
        public void deleteExpired(Instant now) {
            store.entrySet().removeIf(e -> !now.isBefore(e.getValue().getExpiresAt()));
        }

        private PendingRegistration copy(PendingRegistration src) {
            PendingRegistration c = new PendingRegistration();
            c.setId(src.getId());
            c.setFullName(src.getFullName());
            c.setEmail(src.getEmail());
            c.setPasswordHash(src.getPasswordHash());
            c.setBranchId(src.getBranchId());
            c.setSemesterId(src.getSemesterId());
            c.setOtpHash(src.getOtpHash());
            c.setExpiresAt(src.getExpiresAt());
            c.setAttempts(src.getAttempts());
            c.setResendCount(src.getResendCount());
            c.setLastSentAt(src.getLastSentAt());
            c.setCreatedIp(src.getCreatedIp());
            c.setCreatedAt(src.getCreatedAt());
            return c;
        }
    }

    private static class MutableClock extends Clock {
        private Instant current;

        MutableClock(Instant initial) {
            this.current = initial;
        }

        void advance(Duration duration) {
            this.current = this.current.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
