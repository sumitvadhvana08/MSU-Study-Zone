package com.msustudyzone.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Payload for creating or updating a semester.
 */
public record SemesterRequest(
        @NotNull(message = "Semester number is required")
        @Min(value = 1, message = "Semester number must be at least 1")
        @Max(value = 12, message = "Semester number cannot exceed 12")
        Integer semesterNumber,

        @NotNull(message = "Branch selection is required")
        Long branchId
) {}
