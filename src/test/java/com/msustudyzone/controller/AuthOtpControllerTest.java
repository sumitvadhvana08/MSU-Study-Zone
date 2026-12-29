package com.msustudyzone.controller;

import com.msustudyzone.exception.GlobalExceptionHandler;
import com.msustudyzone.model.Branch;
import com.msustudyzone.model.PendingRegistration;
import com.msustudyzone.model.Semester;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.PendingRegistrationRepository;
import com.msustudyzone.repository.SemesterRepository;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.service.AuthService;
import com.msustudyzone.service.GoogleAuthService;
import com.msustudyzone.service.OtpRateLimiter;
import com.msustudyzone.service.RegistrationOtpService;
import com.msustudyzone.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end standalone MockMvc tests for AuthController registration OTP endpoints
 * wired to a real RegistrationOtpService, in-memory pending repository, and fake mail sender.
 */
class AuthOtpControllerTest {

    private record TestEnv(MockMvc mvc, FakeMailSender mailSender, MutableClock clock) {}

    private TestEnv buildEnv() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-29T10:00:00Z"));
        FakeMailSender mailSender = new FakeMailSender();
        PendingRegistrationRepository pendingRepo = new InMemoryPendingRepo();

        BranchRepository branchRepo = mock(BranchRepository.class);
        SemesterRepository semesterRepo = mock(SemesterRepository.class);
        UserRepository userRepo = mock(UserRepository.class);

        Branch branch = new Branch();
        branch.setId(1L);
        branch.setName("Computer Science & Engineering");
        Semester sem = new Semester();
        sem.setId(1L);
        sem.setBranchId(1L);
        sem.setSemesterNumber(3);

        when(branchRepo.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepo.findById(1L)).thenReturn(Optional.of(sem));
        when(userRepo.existsByEmail(any())).thenReturn(false);
        when(userRepo.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        RegistrationOtpService otpService = new RegistrationOtpService(
                pendingRepo,
                userRepo,
                branchRepo,
                semesterRepo,
                new BCryptPasswordEncoder(4),
                new OtpRateLimiter(clock),
                mailSender,
                "noreply@msu.ac.in",
                clock
        );

        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new AuthController(
                        mock(AuthService.class),
                        mock(UserService.class),
                        mock(GoogleAuthService.class),
                        otpService
                ))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        return new TestEnv(mvc, mailSender, clock);
    }

    @Test
    void fullHttpOtpFlowReturns202Then429Then200Then201() throws Exception {
        TestEnv env = buildEnv();

        // 1. Register -> 202 Accepted (never returns OTP)
        env.mvc().perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Student",
                                  "email": "student@msu.ac.in",
                                  "password": "StrongPassword1",
                                  "branchId": 1,
                                  "semesterId": 1
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.email").value("student@msu.ac.in"))
                .andExpect(jsonPath("$.data.resendAfterSeconds").value(60))
                .andExpect(jsonPath("$.data.otp").doesNotExist());

        // 2. Immediate resend inside 60s -> 429 Too Many Requests
        env.mvc().perform(post("/api/auth/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student@msu.ac.in\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));

        // 3. Resend after 60s -> 200 OK
        env.clock().advance(Duration.ofSeconds(61));
        env.mvc().perform(post("/api/auth/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student@msu.ac.in\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resendAfterSeconds").value(60));

        // 4. Verify latest OTP -> 201 Created
        Matcher matcher = Pattern.compile("\\b(\\d{6})\\b").matcher(env.mailSender().lastMessage.getText());
        assertTrue(matcher.find());
        String otp = matcher.group(1);

        env.mvc().perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student@msu.ac.in\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("student@msu.ac.in"));

        // 5. Reused OTP -> 400 Bad Request
        env.mvc().perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student@msu.ac.in\",\"otp\":\"" + otp + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mailFailureReturns503ServiceUnavailable() throws Exception {
        TestEnv env = buildEnv();
        env.mailSender().shouldFail = true;

        env.mvc().perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Student",
                                  "email": "down@msu.ac.in",
                                  "password": "StrongPassword1",
                                  "branchId": 1,
                                  "semesterId": 1
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }

    private static class FakeMailSender extends JavaMailSenderImpl {
        SimpleMailMessage lastMessage;
        boolean shouldFail = false;

        @Override
        public void send(SimpleMailMessage simpleMessage) {
            if (shouldFail) {
                throw new MailSendException("Simulated SMTP outage");
            }
            this.lastMessage = simpleMessage;
        }
    }

    private static class InMemoryPendingRepo implements PendingRegistrationRepository {
        private final Map<String, PendingRegistration> store = new HashMap<>();

        @Override
        public Optional<PendingRegistration> findByEmail(String email) {
            return Optional.ofNullable(store.get(email.toLowerCase()));
        }

        @Override
        public PendingRegistration upsert(PendingRegistration reg) {
            store.put(reg.getEmail().toLowerCase(), reg);
            return reg;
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
