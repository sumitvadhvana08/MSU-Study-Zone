package com.msustudyzone.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Payload for toggling student active status.
 */
public record ToggleActiveRequest(
        @NotNull(message = "Active status is required")
        Boolean active
) {}
