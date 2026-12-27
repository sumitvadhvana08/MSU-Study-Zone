package com.msustudyzone.repository;

import com.msustudyzone.model.Semester;

import java.util.List;
import java.util.Optional;

/**
 * Data access interface for Semesters.
 */
public interface SemesterRepository {

    Optional<Semester> findById(Long id);

    List<Semester> findByBranchId(Long branchId);

    boolean existsByBranchIdAndSemesterNumber(Long branchId, Integer semesterNumber);

    boolean existsByBranchIdAndSemesterNumberAndIdNot(Long branchId, Integer semesterNumber, Long id);

    Semester save(Semester semester);

    void update(Semester semester);

    void deleteById(Long id);

    long countSemesters();
}
