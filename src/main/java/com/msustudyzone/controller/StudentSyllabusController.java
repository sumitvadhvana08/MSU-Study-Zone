package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.OverallProgressResponse;
import com.msustudyzone.dto.ProgressToggleRequest;
import com.msustudyzone.dto.SubjectProgressResponse;
import com.msustudyzone.dto.UnitProgressResponse;
import com.msustudyzone.security.SecurityUtils;
import com.msustudyzone.service.SyllabusService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for authenticated students to track their syllabus completion progress.
 */
@RestController
@RequestMapping("/api/student/syllabus")
public class StudentSyllabusController {

    private final SyllabusService syllabusService;

    public StudentSyllabusController(SyllabusService syllabusService) {
        this.syllabusService = syllabusService;
    }

    /**
     * Retrieves overall and per-subject syllabus progress for the authenticated student.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<OverallProgressResponse>> getOverallProgress() {
        Long studentId = SecurityUtils.getCurrentUserId();
        OverallProgressResponse response = syllabusService.getStudentOverallProgress(studentId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Retrieves syllabus units and progress for a single subject.
     */
    @GetMapping("/subjects/{subjectId}")
    public ResponseEntity<ApiResponse<SubjectProgressResponse>> getSubjectProgress(
            @PathVariable Long subjectId) {
        Long studentId = SecurityUtils.getCurrentUserId();
        SubjectProgressResponse response = syllabusService.getStudentSubjectProgress(studentId, subjectId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Marks or unmarks a syllabus unit as completed.
     */
    @PutMapping("/units/{unitId}/progress")
    public ResponseEntity<ApiResponse<UnitProgressResponse>> updateUnitProgress(
            @PathVariable Long unitId,
            @Valid @RequestBody ProgressToggleRequest request) {
        Long studentId = SecurityUtils.getCurrentUserId();
        UnitProgressResponse response = syllabusService.toggleUnitProgress(studentId, unitId, request.completed());
        String msg = request.completed() ? "Unit marked as completed" : "Unit marked as incomplete";
        return ResponseEntity.ok(ApiResponse.success(msg, response));
    }
}
