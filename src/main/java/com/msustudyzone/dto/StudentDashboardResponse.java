package com.msustudyzone.dto;

import java.util.List;

/**
 * Aggregated personal dashboard data for an authenticated student.
 */
public record StudentDashboardResponse(
        UserResponse profile,
        List<SubjectResponse> enrolledSubjects,
        List<StudyMaterialResponse> recentMaterials,
        List<TimetableResponse> upcomingTimetable,
        int totalUnits,
        int completedUnits,
        double overallCompletionPercentage
) {}
