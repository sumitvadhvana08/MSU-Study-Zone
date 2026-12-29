package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.StudyMaterialResponse;
import com.msustudyzone.model.StudyMaterial;
import com.msustudyzone.service.StudyMaterialService;
import com.msustudyzone.util.FileValidationUtil;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for authenticated students to browse and securely download
 * study materials belonging to their enrolled branch and semester.
 */
@RestController
@RequestMapping("/api/student/materials")
public class StudentStudyMaterialController {

    private final StudyMaterialService studyMaterialService;

    public StudentStudyMaterialController(StudyMaterialService studyMaterialService) {
        this.studyMaterialService = studyMaterialService;
    }

    /**
     * Lists study materials scoped to the student's branch and semester.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<StudyMaterialResponse>>> listStudentMaterials(
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String materialType) {
        List<StudyMaterialResponse> list = studyMaterialService.listMaterialsForCurrentStudent(subjectId, search, materialType);
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    /**
     * Retrieves material details.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StudyMaterialResponse>> getMaterialById(@PathVariable Long id) {
        StudyMaterialResponse response = studyMaterialService.getMaterialById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Downloads/streams the document file, verifying that the document belongs to
     * the student's enrolled branch and semester.
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadMaterial(@PathVariable Long id) {
        StudyMaterial material = studyMaterialService.getMaterialEntity(id);
        Resource resource = studyMaterialService.downloadMaterial(id);
        MediaType mediaType = FileValidationUtil.determineMediaType(material.getFileName());

        String safeName = FileValidationUtil.sanitizeFileName(material.getFileName());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeName + "\"")
                .body(resource);
    }

    /**
     * Opens/streams the document inline for viewing in the browser, verifying student ownership.
     */
    @GetMapping("/{id}/view")
    public ResponseEntity<Resource> viewMaterial(@PathVariable Long id) {
        StudyMaterial material = studyMaterialService.getMaterialEntity(id);
        Resource resource = studyMaterialService.downloadMaterial(id);
        MediaType mediaType = FileValidationUtil.determineMediaType(material.getFileName());

        String safeName = FileValidationUtil.sanitizeFileName(material.getFileName());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + safeName + "\"")
                .body(resource);
    }
}
