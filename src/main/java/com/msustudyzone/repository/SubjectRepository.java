package com.msustudyzone.repository;

import com.msustudyzone.model.Subject;

import java.util.List;
import java.util.Optional;

/**
 * Data access interface for academic Subjects.
 */
public interface SubjectRepository {

    Optional<Subject> findById(Long id);

    List<Subject> findAll(Long branchId, Long semesterId, String search);

    List<Subject> findByBranchIdAndSemesterId(Long branchId, Long semesterId);

    boolean existsByBranchIdAndSemesterIdAndCode(Long branchId, Long semesterId, String code);

    boolean existsByBranchIdAndSemesterIdAndCodeAndIdNot(Long branchId, Long semesterId, String code, Long id);

    Subject save(Subject subject);

    void update(Subject subject);

    void deleteById(Long id);

    long countSubjects();
}
