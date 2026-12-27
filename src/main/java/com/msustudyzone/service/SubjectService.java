package com.msustudyzone.service;

import com.msustudyzone.dto.SubjectRequest;
import com.msustudyzone.dto.SubjectResponse;

import java.util.List;

/**
 * Service managing academic subjects mapped to branch and semester.
 */
public interface SubjectService {

    List<SubjectResponse> getAllSubjects(Long branchId, Long semesterId, String search);

    List<SubjectResponse> getSubjectsByBranchAndSemester(Long branchId, Long semesterId);

    SubjectResponse getSubjectById(Long id);

    SubjectResponse createSubject(SubjectRequest request);

    SubjectResponse updateSubject(Long id, SubjectRequest request);

    void deleteSubject(Long id);
}
