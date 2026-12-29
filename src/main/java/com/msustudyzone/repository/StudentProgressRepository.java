package com.msustudyzone.repository;

import com.msustudyzone.dto.UnitProgressResponse;

import java.util.List;

/**
 * Data access interface for student syllabus progress tracking.
 */
public interface StudentProgressRepository {

    List<UnitProgressResponse> findUnitsWithProgressByStudentAndSubject(Long studentId, Long subjectId);

    void upsertProgress(Long studentId, Long unitId, boolean completed);

    int countCompletedUnitsByStudent(Long studentId);

    int countCompletedUnitsForBranchAndSemester(Long studentId, Long branchId, Long semesterId);

    int countTotalUnitsForBranchAndSemester(Long branchId, Long semesterId);
}
