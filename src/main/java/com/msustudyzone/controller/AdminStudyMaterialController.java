package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.StudyMaterialResponse;
import com.msustudyzone.dto.StudyMaterialUpdateRequest;
import com.msustudyzone.model.StudyMaterial;
import com.msustudyzone.service.StudyMaterialService;
import com.msustudyzone.util.FileValidationUtil;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Administrative endpoints for uploading, managing, updating, and deleting study materials.
 */
@RestController
@RequestMapping("/api/admin/materials")
public class AdminStudyMaterialController {

    private final StudyMaterialService studyMaterialService;

    public AdminStudyMaterialController(StudyMaterialService studyMaterialService) {
        this.studyMaterialService = studyMaterialService;
    }

    /**
     * Uploads a new study material document (PDF or PPT/PPTX).
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<StudyMaterialResponse>> uploadMaterial(
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam("subjectId") Long subjectId,
            @RequestParam(value = "materialType", defaultValue = "FACULTY_MATERIAL") String materialType,
            @RequestParam("file") MultipartFile file) {
        StudyMaterialResponse response = studyMaterialService.uploadMaterial(title, description, subjectId, materialType, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Study material uploaded successfully", response));
    }

    /**
     * Lists and filters study materials.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<StudyMaterialResponse>>> listMaterials(
            @RequestParam(required = false) Long branchId,
            @RequestParam(required = false) Long semesterId,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String materialType) {
        List<StudyMaterialResponse> list = studyMaterialService.listMaterials(branchId, semesterId, subjectId, search, materialType);
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    /**
     * Retrieves metadata for a specific material.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StudyMaterialResponse>> getMaterialById(@PathVariable Long id) {
        StudyMaterialResponse response = studyMaterialService.getMaterialById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Updates metadata (title, description, subject) for an existing study material.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<StudyMaterialResponse>> updateMetadata(
            @PathVariable Long id,
            @Valid @RequestBody StudyMaterialUpdateRequest request) {
        StudyMaterialResponse response = studyMaterialService.updateMetadata(id, request);
        return ResponseEntity.ok(ApiResponse.success("Study material metadata updated successfully", response));
    }

    /**
     * Deletes study material metadata and removes the physical PDF from disk.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteMaterial(@PathVariable Long id) {
        studyMaterialService.deleteMaterial(id);
        return ResponseEntity.ok(ApiResponse.success("Study material deleted successfully"));
    }

    /**
     * Downloads/streams the document file as an attachment for administrators.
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
     * Opens/streams the document file inline in the browser for viewing.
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
