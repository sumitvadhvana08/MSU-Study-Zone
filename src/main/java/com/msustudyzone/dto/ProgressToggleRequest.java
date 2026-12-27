package com.msustudyzone.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Payload for toggling or updating a unit's completion state.
 */
public record ProgressToggleRequest(
        @NotNull(message = "Completed status is required")
        Boolean completed
) {}
