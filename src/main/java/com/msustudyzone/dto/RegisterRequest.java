package com.msustudyzone.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload for student self-registration.
 */
public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 50, message = "Password must be at least 6 characters")
        String password,

        @NotNull(message = "Branch selection is required")
        Long branchId,

        @NotNull(message = "Semester selection is required")
        Long semesterId,

        String otp
) {
    public RegisterRequest(String fullName, String email, String password, Long branchId, Long semesterId) {
        this(fullName, email, password, branchId, semesterId, null);
    }
}
