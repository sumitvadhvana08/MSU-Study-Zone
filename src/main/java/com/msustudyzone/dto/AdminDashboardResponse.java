package com.msustudyzone.dto;

import java.util.List;

/**
 * Aggregated administrative metrics, counts, and recent platform activities.
 */
public record AdminDashboardResponse(
        long totalStudents,
        long totalBranches,
        long totalSubjects,
        long totalMaterials,
        long totalTimetableEntries,
        long totalSyllabusUnits,
        List<StudyMaterialResponse> recentUploads,
        List<UserResponse> recentStudents
) {}
