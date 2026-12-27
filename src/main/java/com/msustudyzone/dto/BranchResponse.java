package com.msustudyzone.dto;

import com.msustudyzone.model.Branch;

import java.time.LocalDateTime;

/**
 * Public representation of an academic branch.
 */
public record BranchResponse(
        Long id,
        String name,
        String description,
        LocalDateTime createdAt
) {
    public static BranchResponse fromBranch(Branch branch) {
        return new BranchResponse(
                branch.getId(),
                branch.getName(),
                branch.getDescription(),
                branch.getCreatedAt()
        );
    }
}
