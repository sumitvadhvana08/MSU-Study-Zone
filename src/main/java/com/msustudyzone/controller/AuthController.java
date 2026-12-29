package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.GoogleLoginRequest;
import com.msustudyzone.dto.LoginRequest;
import com.msustudyzone.dto.RegisterRequest;
import com.msustudyzone.dto.SendOtpRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.service.AuthService;
import com.msustudyzone.service.EmailVerificationService;
import com.msustudyzone.service.GoogleAuthService;
import com.msustudyzone.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public authentication endpoints for user login, registration, session check, and CSRF token retrieval.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final GoogleAuthService googleAuthService;
    private final EmailVerificationService emailVerificationService;

    public AuthController(AuthService authService,
                          UserService userService,
                          GoogleAuthService googleAuthService,
                          EmailVerificationService emailVerificationService) {
        this.authService = authService;
        this.userService = userService;
        this.googleAuthService = googleAuthService;
        this.emailVerificationService = emailVerificationService;
    }

    /**
     * Authenticates an administrator or student.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<UserResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        UserResponse user = authService.login(request, httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success("Login successful", user));
    }

    /**
     * Authenticates or registers a user via Google OAuth2 ID Token.
     */
    @PostMapping("/google")
    public ResponseEntity<ApiResponse<UserResponse>> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        UserResponse user = googleAuthService.authenticateGoogleUser(request, httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success("Google authentication successful", user));
    }

    /**
     * Reports whether SMTP email verification OTP is required during registration.
     */
    @GetMapping("/email-config")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> getEmailConfig() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of("otpRequired", emailVerificationService.isOtpRequired())
        ));
    }

    /**
     * Sends a 6-digit SMTP verification OTP to an unregistered email address.
     */
    @PostMapping("/send-otp")
    public ResponseEntity<ApiResponse<Void>> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        emailVerificationService.sendRegistrationOtp(request.email());
        return ResponseEntity.ok(ApiResponse.success("Verification code sent to your email."));
    }

    /**
     * Registers a new student account.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        emailVerificationService.verifyAndConsumeOtp(request.email(), request.otp());
        UserResponse createdStudent = userService.registerStudent(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registration successful. You can now login.", createdStudent));
    }

    /**
     * Terminates the current HTTP session and clears security context.
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        authService.logout(httpRequest, httpResponse);
        return ResponseEntity.ok(ApiResponse.success("Logout successful"));
    }

    /**
     * Returns the profile of the currently authenticated user.
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser() {
        UserResponse currentUser = userService.getCurrentUserProfile();
        return ResponseEntity.ok(ApiResponse.success(currentUser));
    }

    /**
     * Resolves and returns the CSRF token to initialize client state if required.
     */
    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<String>> getCsrfToken(CsrfToken csrfToken) {
        String token = csrfToken != null ? csrfToken.getToken() : "";
        return ResponseEntity.ok(ApiResponse.success("CSRF token available", token));
    }
}
