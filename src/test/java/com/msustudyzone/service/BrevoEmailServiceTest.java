package com.msustudyzone.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.msustudyzone.dto.PendingRegistrationResponse;
import com.msustudyzone.dto.RegisterRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.dto.VerifyOtpRequest;
import com.msustudyzone.exception.MailDeliveryException;
import com.msustudyzone.model.Branch;
import com.msustudyzone.model.PendingRegistration;
import com.msustudyzone.model.Semester;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.PendingRegistrationRepository;
import com.msustudyzone.repository.SemesterRepository;
import com.msustudyzone.repository.UserRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Offline mock HTTP tests for BrevoEmailService and its integration with RegistrationOtpService.
 * Verifies exact request shape, status-only error logging, and zero leakage of API key or OTP.
 */
class BrevoEmailServiceTest {

    private static final String FAKE_API_KEY = "xkeysib-test-secret-should-never-leak";
    private static final String TEST_OTP = "482917";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private HttpServer server;
    private String apiUrl;
    private ListAppender<ILoggingEvent> logAppender;
    private Logger brevoLogger;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        apiUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v3/smtp/email";

        brevoLogger = (Logger) LoggerFactory.getLogger(BrevoEmailService.class);
        logAppender = new ListAppender<>();
        logAppender.start();
        brevoLogger.addAppender(logAppender);
    }

    @AfterEach
    void tearDown() {
        if (brevoLogger != null && logAppender != null) {
            brevoLogger.detachAppender(logAppender);
        }
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsExpectedPayloadAndHeadersWithoutLoggingApiKeyOrOtp() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> apiKeyHeader = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        AtomicReference<String> accept = new AtomicReference<>();
        AtomicReference<String> body = new AtomicReference<>();

        server.createContext("/v3/smtp/email", exchange -> {
            method.set(exchange.getRequestMethod());
            apiKeyHeader.set(exchange.getRequestHeaders().getFirst("api-key"));
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            accept.set(exchange.getRequestHeaders().getFirst("Accept"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] resp = "{\"messageId\":\"<mock-id>\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();

        BrevoEmailService service = new BrevoEmailService(
                FAKE_API_KEY,
                apiUrl,
                "MSU Study Zone <noreply@msu.ac.in>",
                RestClient.create()
        );

        assertTrue(service.isConfigured());
        service.sendTextEmail("student@msu.ac.in", "Verify email", "Code: " + TEST_OTP);

        assertEquals("POST", method.get());
        assertEquals(FAKE_API_KEY, apiKeyHeader.get());
        assertTrue(contentType.get().contains("application/json"));
        assertTrue(accept.get().contains("application/json"));

        JsonNode json = OBJECT_MAPPER.readTree(body.get());
        assertEquals("MSU Study Zone", json.path("sender").path("name").asText());
        assertEquals("noreply@msu.ac.in", json.path("sender").path("email").asText());
        assertEquals("student@msu.ac.in", json.path("to").get(0).path("email").asText());
        assertEquals("Verify email", json.path("subject").asText());
        assertTrue(json.path("textContent").asText().contains(TEST_OTP));

        String logs = collectLogs();
        assertFalse(logs.contains(FAKE_API_KEY), "API key must never be logged");
        assertFalse(logs.contains(TEST_OTP), "OTP must never be logged");
    }

    @Test
    void logsHttpStatusOnFailureWithoutLeakingKeyOrOtp() {
        server.createContext("/v3/smtp/email", exchange -> {
            byte[] resp = ("{\"message\":\"bad " + FAKE_API_KEY + " " + TEST_OTP + "\"}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(401, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();

        BrevoEmailService service = new BrevoEmailService(
                FAKE_API_KEY,
                apiUrl,
                "noreply@msu.ac.in",
                RestClient.create()
        );

        MailDeliveryException ex = assertThrows(MailDeliveryException.class,
                () -> service.sendTextEmail("student@msu.ac.in", "Verify email", "Code: " + TEST_OTP));

        assertFalse(ex.getMessage().contains(FAKE_API_KEY));
        assertFalse(ex.getMessage().contains(TEST_OTP));

        String logs = collectLogs();
        assertTrue(logs.contains("401"), "Brevo HTTP error status must be logged");
        assertFalse(logs.contains(FAKE_API_KEY), "API key must never be logged");
        assertFalse(logs.contains(TEST_OTP), "OTP must never be logged");
    }

    @Test
    void missingMailFromFailsWithoutCallingBrevoOrLeakingKey() {
        AtomicInteger hits = new AtomicInteger();
        server.createContext("/v3/smtp/email", exchange -> {
            hits.incrementAndGet();
            exchange.sendResponseHeaders(201, 0);
            exchange.close();
        });
        server.start();

        BrevoEmailService service = new BrevoEmailService(FAKE_API_KEY, apiUrl, "   ", RestClient.create());
        assertThrows(MailDeliveryException.class,
                () -> service.sendTextEmail("student@msu.ac.in", "Verify email", "Code: " + TEST_OTP));
        assertEquals(0, hits.get());
        assertFalse(collectLogs().contains(FAKE_API_KEY));
    }

    @Test
    void registrationOtpServiceUsesBrevoWhenConfiguredAndRollsBackOnError() throws Exception {
        AtomicInteger statusToReturn = new AtomicInteger(201);
        AtomicReference<String> lastBody = new AtomicReference<>();

        server.createContext("/v3/smtp/email", exchange -> {
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            int status = statusToReturn.get();
            byte[] resp = (status == 201 ? "{\"messageId\":\"ok\"}" : "{\"message\":\"err\"}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();

        InMemoryPendingRepo pendingRepo = new InMemoryPendingRepo();
        UserRepository userRepo = mock(UserRepository.class);
        BranchRepository branchRepo = mock(BranchRepository.class);
        SemesterRepository semesterRepo = mock(SemesterRepository.class);

        Branch branch = new Branch();
        branch.setId(1L);
        Semester sem = new Semester();
        sem.setId(1L);
        sem.setBranchId(1L);
        sem.setSemesterNumber(3);

        when(branchRepo.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepo.findById(1L)).thenReturn(Optional.of(sem));
        when(userRepo.existsByEmail(any())).thenReturn(false);
        when(userRepo.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });

        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-29T10:00:00Z"), ZoneOffset.UTC);
        BrevoEmailService brevo = new BrevoEmailService(FAKE_API_KEY, apiUrl, "noreply@msu.ac.in", RestClient.create());
        RegistrationOtpService otpService = new RegistrationOtpService(
                pendingRepo,
                userRepo,
                branchRepo,
                semesterRepo,
                new BCryptPasswordEncoder(4),
                new OtpRateLimiter(fixedClock),
                brevo,
                null,
                "noreply@msu.ac.in",
                fixedClock
        );

        // 1. Success flow over Brevo HTTPS API (no JavaMailSender needed)
        PendingRegistrationResponse pending = otpService.startRegistration(
                new RegisterRequest("Sumit", "sumit@msu.ac.in", "StrongPass1", 1L, 1L),
                "10.0.0.10"
        );
        assertEquals("sumit@msu.ac.in", pending.email());

        JsonNode sentJson = OBJECT_MAPPER.readTree(lastBody.get());
        Matcher matcher = Pattern.compile("\\b(\\d{6})\\b").matcher(sentJson.path("textContent").asText());
        assertTrue(matcher.find(), "Brevo payload must include a 6-digit OTP");
        String otp = matcher.group(1);

        UserResponse created = otpService.verifyOtpAndCreateUser(new VerifyOtpRequest("sumit@msu.ac.in", otp), "10.0.0.10");
        assertEquals("sumit@msu.ac.in", created.email());
        assertFalse(collectLogs().contains(otp), "OTP must never appear in logs");

        // 2. Brevo 500 error rolls back pending row and logs status
        statusToReturn.set(500);
        assertThrows(MailDeliveryException.class, () -> otpService.startRegistration(
                new RegisterRequest("Fail User", "fail@msu.ac.in", "StrongPass1", 1L, 1L),
                "10.0.0.11"
        ));
        assertTrue(pendingRepo.findByEmail("fail@msu.ac.in").isEmpty());
        assertTrue(collectLogs().contains("500"));
        assertFalse(collectLogs().contains(FAKE_API_KEY));
    }

    private String collectLogs() {
        StringBuilder sb = new StringBuilder();
        for (ILoggingEvent event : logAppender.list) {
            sb.append(event.getFormattedMessage()).append('\n');
        }
        return sb.toString();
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
}
