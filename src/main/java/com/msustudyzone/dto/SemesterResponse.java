package com.msustudyzone.dto;

import com.msustudyzone.model.Semester;

import java.time.LocalDateTime;

/**
 * Public representation of an academic semester.
 */
public record SemesterResponse(
        Long id,
        Integer semesterNumber,
        Long branchId,
        String branchName,
        LocalDateTime createdAt
) {
    public static SemesterResponse fromSemester(Semester semester) {
        return new SemesterResponse(
                semester.getId(),
                semester.getSemesterNumber(),
                semester.getBranchId(),
                semester.getBranchName(),
                semester.getCreatedAt()
        );
    }
}
