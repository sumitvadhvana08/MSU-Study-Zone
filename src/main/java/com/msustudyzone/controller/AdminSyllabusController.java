package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.SyllabusUnitRequest;
import com.msustudyzone.dto.SyllabusUnitResponse;
import com.msustudyzone.service.SyllabusService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administrative endpoints for managing instructional syllabus units.
 */
@RestController
@RequestMapping("/api/admin/syllabus")
public class AdminSyllabusController {

    private final SyllabusService syllabusService;

    public AdminSyllabusController(SyllabusService syllabusService) {
        this.syllabusService = syllabusService;
    }

    @GetMapping("/subjects/{subjectId}/units")
    public ResponseEntity<ApiResponse<List<SyllabusUnitResponse>>> getUnitsForSubject(@PathVariable Long subjectId) {
        List<SyllabusUnitResponse> units = syllabusService.getUnitsBySubjectId(subjectId);
        return ResponseEntity.ok(ApiResponse.success(units));
    }

    @GetMapping("/units/{id}")
    public ResponseEntity<ApiResponse<SyllabusUnitResponse>> getUnitById(@PathVariable Long id) {
        SyllabusUnitResponse unit = syllabusService.getUnitById(id);
        return ResponseEntity.ok(ApiResponse.success(unit));
    }

    @PostMapping("/units")
    public ResponseEntity<ApiResponse<SyllabusUnitResponse>> createUnit(
            @Valid @RequestBody SyllabusUnitRequest request) {
        SyllabusUnitResponse created = syllabusService.createUnit(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Syllabus unit created successfully", created));
    }

    @PutMapping("/units/{id}")
    public ResponseEntity<ApiResponse<SyllabusUnitResponse>> updateUnit(
            @PathVariable Long id,
            @Valid @RequestBody SyllabusUnitRequest request) {
        SyllabusUnitResponse updated = syllabusService.updateUnit(id, request);
        return ResponseEntity.ok(ApiResponse.success("Syllabus unit updated successfully", updated));
    }

    @DeleteMapping("/units/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteUnit(@PathVariable Long id) {
        syllabusService.deleteUnit(id);
        return ResponseEntity.ok(ApiResponse.success("Syllabus unit deleted successfully"));
    }
}
