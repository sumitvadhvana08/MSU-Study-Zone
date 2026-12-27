package com.msustudyzone.dto;

import com.msustudyzone.model.Role;
import com.msustudyzone.model.User;

import java.time.LocalDateTime;

/**
 * Safe public representation of a user profile. Never exposes password hashes.
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        Long branchId,
        String branchName,
        Long semesterId,
        Integer semesterNumber,
        boolean active,
        String pictureUrl,
        String authProvider,
        LocalDateTime createdAt
) {
    public static UserResponse fromUser(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getBranchId(),
                user.getBranchName(),
                user.getSemesterId(),
                user.getSemesterNumber(),
                user.isActive(),
                user.getPictureUrl(),
                user.getAuthProvider() != null ? user.getAuthProvider() : "LOCAL",
                user.getCreatedAt()
        );
    }
}
