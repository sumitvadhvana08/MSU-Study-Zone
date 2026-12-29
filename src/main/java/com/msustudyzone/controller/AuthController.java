package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.GoogleLoginRequest;
import com.msustudyzone.dto.LoginRequest;
import com.msustudyzone.dto.PendingRegistrationResponse;
import com.msustudyzone.dto.RegisterRequest;
import com.msustudyzone.dto.SendOtpRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.dto.VerifyOtpRequest;
import com.msustudyzone.service.AuthService;
import com.msustudyzone.service.GoogleAuthService;
import com.msustudyzone.service.RegistrationOtpService;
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

/**
 * Public authentication endpoints for user login, OTP-verified registration,
 * session check, and CSRF token retrieval.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final GoogleAuthService googleAuthService;
    private final RegistrationOtpService registrationOtpService;

    public AuthController(AuthService authService,
                          UserService userService,
                          GoogleAuthService googleAuthService,
                          RegistrationOtpService registrationOtpService) {
        this.authService = authService;
        this.userService = userService;
        this.googleAuthService = googleAuthService;
        this.registrationOtpService = registrationOtpService;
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
     * Starts student registration by storing a pending registration with hashed password and OTP,
     * then sending a 6-digit verification code via SMTP. Does not create the user until verified.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<PendingRegistrationResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {
        PendingRegistrationResponse pending = registrationOtpService.startRegistration(request, httpRequest.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success("Verification code sent to your email.", pending));
    }

    /**
     * Verifies the 6-digit email OTP and creates the student account.
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<UserResponse>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request,
            HttpServletRequest httpRequest) {
        UserResponse createdStudent = registrationOtpService.verifyOtpAndCreateUser(request, httpRequest.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Email verified. Your account has been created and you can now sign in.", createdStudent));
    }

    /**
     * Resends a fresh 6-digit OTP for an existing pending registration (60s cooldown).
     */
    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponse<PendingRegistrationResponse>> resendOtp(
            @Valid @RequestBody SendOtpRequest request,
            HttpServletRequest httpRequest) {
        PendingRegistrationResponse pending = registrationOtpService.resendOtp(request.email(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(ApiResponse.success("A new verification code has been sent to your email.", pending));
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
