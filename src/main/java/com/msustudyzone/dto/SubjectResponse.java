package com.msustudyzone.dto;

import com.msustudyzone.model.Subject;

import java.time.LocalDateTime;

/**
 * Public representation of an academic subject.
 */
public record SubjectResponse(
        Long id,
        String name,
        String code,
        Long branchId,
        String branchName,
        Long semesterId,
        Integer semesterNumber,
        LocalDateTime createdAt
) {
    public static SubjectResponse fromSubject(Subject subject) {
        return new SubjectResponse(
                subject.getId(),
                subject.getName(),
                subject.getCode(),
                subject.getBranchId(),
                subject.getBranchName(),
                subject.getSemesterId(),
                subject.getSemesterNumber(),
                subject.getCreatedAt()
        );
    }
}
