package com.msustudyzone.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Payload sent from Google Identity Services on frontend containing the verified ID token.
 */
public record GoogleLoginRequest(
        @NotBlank(message = "Google credential token is required")
        String credential,

        Long branchId,
        Long semesterId
) {}
