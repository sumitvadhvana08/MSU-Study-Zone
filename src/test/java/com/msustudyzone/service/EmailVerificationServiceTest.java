package com.msustudyzone.service;

import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmailVerificationServiceTest {

    @Test
    void shouldSkipVerificationWhenDisabled() {
        EmailVerificationService service = new EmailVerificationService(
                mock(UserRepository.class), null, false, ""
        );
        assertDoesNotThrow(() -> service.verifyAndConsumeOtp("a@b.com", null));
    }

    @Test
    void shouldSendAndVerifyOtpOnceWhenEnabled() {
        UserRepository userRepo = mock(UserRepository.class);
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(userRepo.existsByEmail("student@msu.ac.in")).thenReturn(false);

        EmailVerificationService service = new EmailVerificationService(
                userRepo, mailSender, true, "noreply@msu.ac.in"
        );

        service.sendRegistrationOtp("student@msu.ac.in");

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        String body = captor.getValue().getText();
        Matcher matcher = Pattern.compile("(\\d{6})").matcher(body);
        assertTrue(matcher.find(), "Email body should contain a 6-digit OTP");
        String otp = matcher.group(1);

        assertThrows(BadRequestException.class, () -> service.verifyAndConsumeOtp("student@msu.ac.in", "000000"));
        assertDoesNotThrow(() -> service.verifyAndConsumeOtp("student@msu.ac.in", otp));
        // Second use of consumed OTP must fail
        assertThrows(BadRequestException.class, () -> service.verifyAndConsumeOtp("student@msu.ac.in", otp));
    }

    @Test
    void shouldRejectOtpRequestForExistingEmail() {
        UserRepository userRepo = mock(UserRepository.class);
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(userRepo.existsByEmail("taken@msu.ac.in")).thenReturn(true);

        EmailVerificationService service = new EmailVerificationService(
                userRepo, mailSender, true, "noreply@msu.ac.in"
        );

        assertThrows(BadRequestException.class, () -> service.sendRegistrationOtp("taken@msu.ac.in"));
    }
}
