package com.msustudyzone.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload for updating study material metadata.
 */
public record StudyMaterialUpdateRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 2, max = 200, message = "Title must be between 2 and 200 characters")
        String title,

        String description,

        @NotNull(message = "Subject selection is required")
        Long subjectId,

        String materialType
) {}
