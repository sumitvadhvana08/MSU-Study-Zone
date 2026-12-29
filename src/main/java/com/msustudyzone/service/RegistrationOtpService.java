package com.msustudyzone.service;

import com.msustudyzone.dto.PendingRegistrationResponse;
import com.msustudyzone.dto.RegisterRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.dto.VerifyOtpRequest;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.MailDeliveryException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.exception.TooManyRequestsException;
import com.msustudyzone.model.PendingRegistration;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.Semester;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.PendingRegistrationRepository;
import com.msustudyzone.repository.SemesterRepository;
import com.msustudyzone.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Handles DB-backed email OTP registration:
 * Register -> store pending registration (hashed password + hashed OTP) -> send 6-digit OTP ->
 * Verify -> atomically delete pending row and create student account in users.
 *
 * Never logs or returns the plaintext OTP.
 */
@Service
public class RegistrationOtpService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationOtpService.class);

    public static final Duration OTP_TTL = Duration.ofMinutes(10);
    public static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    public static final int MAX_ATTEMPTS = 5;

    private final PendingRegistrationRepository pendingRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final SemesterRepository semesterRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpRateLimiter rateLimiter;
    private final BrevoEmailService brevoEmailService;
    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    @Autowired
    public RegistrationOtpService(
            PendingRegistrationRepository pendingRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            SemesterRepository semesterRepository,
            PasswordEncoder passwordEncoder,
            OtpRateLimiter rateLimiter,
            @Autowired(required = false) BrevoEmailService brevoEmailService,
            @Autowired(required = false) JavaMailSender mailSender,
            @Value("${app.mail.from:}") String fromAddress) {
        this(
                pendingRepository,
                userRepository,
                branchRepository,
                semesterRepository,
                passwordEncoder,
                rateLimiter,
                brevoEmailService,
                mailSender,
                fromAddress,
                Clock.systemUTC()
        );
    }

    public RegistrationOtpService(
            PendingRegistrationRepository pendingRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            SemesterRepository semesterRepository,
            PasswordEncoder passwordEncoder,
            OtpRateLimiter rateLimiter,
            JavaMailSender mailSender,
            String fromAddress,
            Clock clock) {
        this(
                pendingRepository,
                userRepository,
                branchRepository,
                semesterRepository,
                passwordEncoder,
                rateLimiter,
                null,
                mailSender,
                fromAddress,
                clock
        );
    }

    public RegistrationOtpService(
            PendingRegistrationRepository pendingRepository,
            UserRepository userRepository,
            BranchRepository branchRepository,
            SemesterRepository semesterRepository,
            PasswordEncoder passwordEncoder,
            OtpRateLimiter rateLimiter,
            BrevoEmailService brevoEmailService,
            JavaMailSender mailSender,
            String fromAddress,
            Clock clock) {
        this.pendingRepository = pendingRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.semesterRepository = semesterRepository;
        this.passwordEncoder = passwordEncoder;
        this.rateLimiter = rateLimiter;
        this.brevoEmailService = brevoEmailService;
        this.mailSender = mailSender;
        this.fromAddress = fromAddress != null ? fromAddress.trim() : "";
        this.clock = clock;
    }

    public PendingRegistrationResponse startRegistration(RegisterRequest request, String clientIp) {
        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("An account with this email already exists. Please sign in instead.");
        }

        validateBranchAndSemester(request.branchId(), request.semesterId());

        Instant now = clock.instant();
        pendingRepository.deleteExpired(now);

        Optional<PendingRegistration> existingOpt = pendingRepository.findByEmail(email);
        if (existingOpt.isPresent()) {
            enforceCooldown(existingOpt.get().getLastSentAt(), now);
        }

        rateLimiter.checkAndRecordSend(email, clientIp);

        String otp = generateOtp();
        PendingRegistration pending = new PendingRegistration();
        pending.setFullName(request.fullName().trim());
        pending.setEmail(email);
        pending.setPasswordHash(passwordEncoder.encode(request.password()));
        pending.setBranchId(request.branchId());
        pending.setSemesterId(request.semesterId());
        pending.setOtpHash(passwordEncoder.encode(otp));
        pending.setExpiresAt(now.plus(OTP_TTL));
        pending.setAttempts(0);
        pending.setResendCount(existingOpt.map(p -> p.getResendCount() + 1).orElse(0));
        pending.setLastSentAt(now);
        pending.setCreatedIp(clientIp);

        pendingRepository.upsert(pending);

        try {
            sendOtpEmail(email, otp);
        } catch (MailDeliveryException ex) {
            if (existingOpt.isPresent()) {
                pendingRepository.upsert(existingOpt.get());
            } else {
                pendingRepository.deleteByEmail(email);
            }
            throw ex;
        }

        log.info("Initiated pending email verification for {}", email);
        return new PendingRegistrationResponse(email, (int) RESEND_COOLDOWN.toSeconds(), (int) OTP_TTL.toSeconds());
    }

    public PendingRegistrationResponse resendOtp(String rawEmail, String clientIp) {
        String email = normalizeEmail(rawEmail);

        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("An account with this email already exists. Please sign in instead.");
        }

        Instant now = clock.instant();
        pendingRepository.deleteExpired(now);

        PendingRegistration existing = pendingRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException(
                        "No pending registration found for this email. Please complete the registration form again."
                ));

        enforceCooldown(existing.getLastSentAt(), now);
        rateLimiter.checkAndRecordSend(email, clientIp);

        String previousOtpHash = existing.getOtpHash();
        Instant previousExpiry = existing.getExpiresAt();
        int previousAttempts = existing.getAttempts();
        int previousResendCount = existing.getResendCount();
        Instant previousLastSent = existing.getLastSentAt();

        String newOtp = generateOtp();
        String newOtpHash = passwordEncoder.encode(newOtp);
        Instant newExpiry = now.plus(OTP_TTL);
        int newResendCount = previousResendCount + 1;

        pendingRepository.updateOtp(email, newOtpHash, newExpiry, 0, newResendCount, now);

        try {
            sendOtpEmail(email, newOtp);
        } catch (MailDeliveryException ex) {
            pendingRepository.updateOtp(email, previousOtpHash, previousExpiry, previousAttempts, previousResendCount, previousLastSent);
            throw ex;
        }

        log.info("Resent registration verification email to {}", email);
        return new PendingRegistrationResponse(email, (int) RESEND_COOLDOWN.toSeconds(), (int) OTP_TTL.toSeconds());
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public UserResponse verifyOtpAndCreateUser(VerifyOtpRequest request, String clientIp) {
        rateLimiter.checkAndRecordVerify(clientIp);

        String email = normalizeEmail(request.email());
        String otp = request.otp() == null ? "" : request.otp().trim();

        if (!otp.matches("\\d{6}")) {
            throw new BadRequestException("Please enter a valid 6-digit verification code.");
        }

        if (userRepository.existsByEmail(email)) {
            pendingRepository.deleteByEmail(email);
            throw new BadRequestException("An account with this email already exists. Please sign in instead.");
        }

        Instant now = clock.instant();
        PendingRegistration pending = pendingRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException(
                        "No pending verification found or this code was already used. Please register again."
                ));

        if (!now.isBefore(pending.getExpiresAt())) {
            pendingRepository.deleteByEmail(email);
            throw new BadRequestException("Verification code has expired. Please request a new code.");
        }

        if (pending.getAttempts() >= MAX_ATTEMPTS) {
            pendingRepository.deleteByEmail(email);
            throw new BadRequestException("Too many incorrect attempts. Please register again to receive a new code.");
        }

        if (!passwordEncoder.matches(otp, pending.getOtpHash())) {
            int newAttempts = pendingRepository.incrementAttempts(email);
            if (newAttempts >= MAX_ATTEMPTS) {
                pendingRepository.deleteByEmail(email);
                throw new BadRequestException("Too many incorrect attempts. Please register again to receive a new code.");
            }
            int remaining = MAX_ATTEMPTS - newAttempts;
            throw new BadRequestException(
                    "Invalid verification code. " + remaining + (remaining == 1 ? " attempt" : " attempts") + " remaining."
            );
        }

        // Atomically consume pending row so the OTP works strictly once
        int deleted = pendingRepository.deleteByEmail(email);
        if (deleted == 0) {
            throw new BadRequestException("Verification code has already been used. Please sign in or register again.");
        }

        User user = new User();
        user.setFullName(pending.getFullName());
        user.setEmail(pending.getEmail());
        user.setPasswordHash(pending.getPasswordHash());
        user.setRole(Role.STUDENT);
        user.setBranchId(pending.getBranchId());
        user.setSemesterId(pending.getSemesterId());
        user.setActive(true);
        user.setAuthProvider("LOCAL");

        User saved = userRepository.save(user);
        log.info("Verified email and created student account id: {} ({})", saved.getId(), saved.getEmail());
        return UserResponse.fromUser(saved);
    }

    private void enforceCooldown(Instant lastSentAt, Instant now) {
        if (lastSentAt == null) {
            return;
        }
        Duration elapsed = Duration.between(lastSentAt, now);
        if (elapsed.compareTo(RESEND_COOLDOWN) < 0) {
            long waitSeconds = Math.max(1, RESEND_COOLDOWN.minus(elapsed).toSeconds());
            throw new TooManyRequestsException(
                    "Please wait " + waitSeconds + " seconds before requesting another verification code."
            );
        }
    }

    private void sendOtpEmail(String toEmail, String otp) {
        String subject = "MSU Study Zone - Email Verification Code";
        String body =
                "Hello,\n\n"
                + "Your 6-digit verification code for MSU Study Zone is:\n\n"
                + "    " + otp + "\n\n"
                + "This code expires in 10 minutes and can only be used once.\n"
                + "If you did not request this account, you can safely ignore this email.";

        // Prefer Brevo HTTPS API when BREVO_API_KEY is configured (required on hosts blocking SMTP)
        if (brevoEmailService != null && brevoEmailService.isConfigured()) {
            brevoEmailService.sendTextEmail(toEmail, subject, body);
            return;
        }

        if (mailSender == null) {
            log.error("Email service is not configured (missing BREVO_API_KEY and MAIL_HOST)");
            throw new MailDeliveryException(
                    "Email service is not configured. Please ask the administrator to set BREVO_API_KEY and MAIL_FROM."
            );
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (!fromAddress.isEmpty()) {
                message.setFrom(fromAddress);
            }
            message.setTo(toEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("Failed to send verification email to {}: {}", toEmail, ex.getClass().getSimpleName());
            throw new MailDeliveryException(
                    "Could not send verification email right now. Please check your email address or try again later.",
                    ex
            );
        }
    }

    private void validateBranchAndSemester(Long branchId, Long semesterId) {
        if (branchRepository.findById(branchId).isEmpty()) {
            throw new ResourceNotFoundException("Selected branch not found with id: " + branchId);
        }

        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Selected semester not found with id: " + semesterId));

        if (!Objects.equals(semester.getBranchId(), branchId)) {
            throw new BadRequestException("Semester " + semester.getSemesterNumber() + " does not belong to the selected branch");
        }
    }

    private String generateOtp() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private static String normalizeEmail(String rawEmail) {
        return rawEmail == null ? "" : rawEmail.trim().toLowerCase();
    }
}
