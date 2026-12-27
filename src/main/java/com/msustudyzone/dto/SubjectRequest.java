package com.msustudyzone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating or updating a subject.
 */
public record SubjectRequest(
        @NotBlank(message = "Subject name is required")
        @Size(min = 2, max = 150, message = "Subject name must be between 2 and 150 characters")
        String name,

        @NotBlank(message = "Subject code is required")
        @Size(min = 2, max = 50, message = "Subject code must be between 2 and 50 characters")
        String code,

        @NotNull(message = "Branch selection is required")
        Long branchId,

        @NotNull(message = "Semester selection is required")
        Long semesterId
) {}
