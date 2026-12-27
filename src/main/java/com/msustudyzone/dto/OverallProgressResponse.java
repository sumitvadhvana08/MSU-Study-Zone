package com.msustudyzone.dto;

import java.util.List;

/**
 * Aggregated syllabus progress across all enrolled subjects for a student.
 */
public record OverallProgressResponse(
        int totalSubjects,
        int totalUnits,
        int completedUnits,
        double overallPercentage,
        List<SubjectProgressResponse> subjects
) {}
