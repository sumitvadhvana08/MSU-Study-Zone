package com.msustudyzone.service;

import com.msustudyzone.dto.OverallProgressResponse;
import com.msustudyzone.dto.SubjectProgressResponse;
import com.msustudyzone.dto.SyllabusUnitRequest;
import com.msustudyzone.dto.SyllabusUnitResponse;
import com.msustudyzone.dto.UnitProgressResponse;

import java.util.List;

/**
 * Service managing syllabus units and student learning progress tracking.
 */
public interface SyllabusService {

    SyllabusUnitResponse createUnit(SyllabusUnitRequest request);

    SyllabusUnitResponse updateUnit(Long id, SyllabusUnitRequest request);

    void deleteUnit(Long id);

    List<SyllabusUnitResponse> getUnitsBySubjectId(Long subjectId);

    SyllabusUnitResponse getUnitById(Long id);

    OverallProgressResponse getStudentOverallProgress(Long studentId);

    SubjectProgressResponse getStudentSubjectProgress(Long studentId, Long subjectId);

    UnitProgressResponse toggleUnitProgress(Long studentId, Long unitId, boolean completed);
}
