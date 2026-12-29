package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.ChangePasswordRequest;
import com.msustudyzone.dto.UpdateProfileRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.CustomUserDetails;
import com.msustudyzone.security.SecurityUtils;
import com.msustudyzone.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for authenticated students to view and update their profile and credentials.
 */
@RestController
@RequestMapping("/api/student/profile")
public class StudentProfileController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;

    public StudentProfileController(UserService userService,
                                    UserRepository userRepository,
                                    SecurityContextRepository securityContextRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.securityContextRepository = securityContextRepository;
    }

    /**
     * Retrieves the profile of the authenticated student.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<UserResponse>> getProfile() {
        Long studentId = SecurityUtils.getCurrentUserId();
        UserResponse response = userService.getUserById(studentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Updates the authenticated student's profile details.
     */
    @PutMapping
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        Long studentId = SecurityUtils.getCurrentUserId();
        UserResponse updated = userService.updateProfile(studentId, request);

        // Refresh the HTTP session principal so branchId/semesterId are never stale
        userRepository.findById(studentId).ifPresent(freshUser -> {
            CustomUserDetails principal = new CustomUserDetails(freshUser);
            Authentication auth = UsernamePasswordAuthenticationToken.authenticated(
                    principal, null, principal.getAuthorities()
            );
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, httpRequest, httpResponse);
        });

        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", updated));
    }

    /**
     * Updates the authenticated student's password.
     */
    @PutMapping("/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request) {
        Long studentId = SecurityUtils.getCurrentUserId();
        userService.changePassword(studentId, request);
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully"));
    }
}
