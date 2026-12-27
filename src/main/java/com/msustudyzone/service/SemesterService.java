package com.msustudyzone.service;

import com.msustudyzone.dto.SemesterRequest;
import com.msustudyzone.dto.SemesterResponse;

import java.util.List;

/**
 * Service managing academic semesters within branches.
 */
public interface SemesterService {

    List<SemesterResponse> getSemestersByBranchId(Long branchId);

    SemesterResponse getSemesterById(Long id);

    SemesterResponse createSemester(SemesterRequest request);

    SemesterResponse updateSemester(Long id, SemesterRequest request);

    void deleteSemester(Long id);
}
