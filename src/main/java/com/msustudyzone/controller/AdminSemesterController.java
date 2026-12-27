package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.SemesterRequest;
import com.msustudyzone.dto.SemesterResponse;
import com.msustudyzone.service.SemesterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administrative endpoints for managing academic semesters.
 */
@RestController
@RequestMapping("/api/admin/semesters")
public class AdminSemesterController {

    private final SemesterService semesterService;

    public AdminSemesterController(SemesterService semesterService) {
        this.semesterService = semesterService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SemesterResponse>>> getSemestersByBranch(
            @RequestParam Long branchId) {
        List<SemesterResponse> semesters = semesterService.getSemestersByBranchId(branchId);
        return ResponseEntity.ok(ApiResponse.success(semesters));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SemesterResponse>> getSemesterById(@PathVariable Long id) {
        SemesterResponse semester = semesterService.getSemesterById(id);
        return ResponseEntity.ok(ApiResponse.success(semester));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SemesterResponse>> createSemester(
            @Valid @RequestBody SemesterRequest request) {
        SemesterResponse created = semesterService.createSemester(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Semester created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SemesterResponse>> updateSemester(
            @PathVariable Long id,
            @Valid @RequestBody SemesterRequest request) {
        SemesterResponse updated = semesterService.updateSemester(id, request);
        return ResponseEntity.ok(ApiResponse.success("Semester updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSemester(@PathVariable Long id) {
        semesterService.deleteSemester(id);
        return ResponseEntity.ok(ApiResponse.success("Semester deleted successfully"));
    }
}
