package com.msustudyzone.security;

import com.msustudyzone.exception.ForbiddenException;
import com.msustudyzone.exception.UnauthorizedException;
import com.msustudyzone.model.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Objects;
import java.util.Optional;

/**
 * Utility helper methods for inspecting the current security context and
 * enforcing ownership authorization rules.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    /**
     * Retrieves the authenticated CustomUserDetails, if present.
     */
    public static Optional<CustomUserDetails> getCurrentUserDetails() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            return Optional.of(userDetails);
        }
        return Optional.empty();
    }

    /**
     * Retrieves the current authenticated user or throws UnauthorizedException.
     */
    public static CustomUserDetails getRequiredCurrentUserDetails() {
        return getCurrentUserDetails()
                .orElseThrow(() -> new UnauthorizedException("User is not authenticated"));
    }

    /**
     * Retrieves the current authenticated user's primary key ID.
     */
    public static Long getCurrentUserId() {
        return getRequiredCurrentUserDetails().getId();
    }

    /**
     * Validates that the logged-in student matches the target student ID,
     * or that the current user has the ADMIN role.
     */
    public static void validateOwnershipOrAdmin(Long targetStudentId) {
        CustomUserDetails currentUser = getRequiredCurrentUserDetails();
        if (currentUser.getRole() == Role.ADMIN) {
            return;
        }
        if (!Objects.equals(currentUser.getId(), targetStudentId)) {
            throw new ForbiddenException("Access denied. You cannot access another student's data.");
        }
    }
}
