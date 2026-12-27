package com.msustudyzone.dto;

import java.util.List;

/**
 * Progress tracking summary for an entire academic subject.
 */
public record SubjectProgressResponse(
        Long subjectId,
        String subjectName,
        String subjectCode,
        int totalUnits,
        int completedUnits,
        double completionPercentage,
        List<UnitProgressResponse> units
) {}
