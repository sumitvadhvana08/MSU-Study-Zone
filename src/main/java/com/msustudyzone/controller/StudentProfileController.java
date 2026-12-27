package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.ChangePasswordRequest;
import com.msustudyzone.dto.UpdateProfileRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.security.SecurityUtils;
import com.msustudyzone.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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

    public StudentProfileController(UserService userService) {
        this.userService = userService;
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
            @Valid @RequestBody UpdateProfileRequest request) {
        Long studentId = SecurityUtils.getCurrentUserId();
        UserResponse updated = userService.updateProfile(studentId, request);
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
