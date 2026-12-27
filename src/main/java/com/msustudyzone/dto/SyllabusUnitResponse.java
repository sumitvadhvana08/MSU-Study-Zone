package com.msustudyzone.dto;

import com.msustudyzone.model.SyllabusUnit;

import java.time.LocalDateTime;

/**
 * Public representation of an instructional syllabus unit.
 */
public record SyllabusUnitResponse(
        Long id,
        Long subjectId,
        String subjectName,
        String subjectCode,
        Integer unitNumber,
        String unitTitle,
        LocalDateTime createdAt
) {
    public static SyllabusUnitResponse fromSyllabusUnit(SyllabusUnit u) {
        return new SyllabusUnitResponse(
                u.getId(),
                u.getSubjectId(),
                u.getSubjectName(),
                u.getSubjectCode(),
                u.getUnitNumber(),
                u.getUnitTitle(),
                u.getCreatedAt()
        );
    }
}
