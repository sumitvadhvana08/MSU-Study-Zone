package com.msustudyzone.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating or updating a syllabus unit.
 */
public record SyllabusUnitRequest(
        @NotNull(message = "Subject selection is required")
        Long subjectId,

        @NotNull(message = "Unit number is required")
        @Min(value = 1, message = "Unit number must be at least 1")
        Integer unitNumber,

        @NotBlank(message = "Unit title is required")
        @Size(min = 2, max = 250, message = "Unit title must be between 2 and 250 characters")
        String unitTitle
) {}
