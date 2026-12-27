package com.msustudyzone.service;

import com.msustudyzone.dto.StudyMaterialResponse;
import com.msustudyzone.dto.StudyMaterialUpdateRequest;
import com.msustudyzone.exception.ForbiddenException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.StudyMaterial;
import com.msustudyzone.repository.StudyMaterialRepository;
import com.msustudyzone.repository.SubjectRepository;
import com.msustudyzone.security.CustomUserDetails;
import com.msustudyzone.security.SecurityUtils;
import com.msustudyzone.util.FileValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;

/**
 * Business service implementation for managing study materials.
 * Handles secure file validation, storage, and branch/semester authorization checks.
 */
@Service
public class StudyMaterialServiceImpl implements StudyMaterialService {

    private static final Logger log = LoggerFactory.getLogger(StudyMaterialServiceImpl.class);

    private final StudyMaterialRepository studyMaterialRepository;
    private final SubjectRepository subjectRepository;
    private final StorageService storageService;

    public StudyMaterialServiceImpl(StudyMaterialRepository studyMaterialRepository,
                                    SubjectRepository subjectRepository,
                                    StorageService storageService) {
        this.studyMaterialRepository = studyMaterialRepository;
        this.subjectRepository = subjectRepository;
        this.storageService = storageService;
    }

    @Override
    @Transactional
    public StudyMaterialResponse uploadMaterial(String title, String description, Long subjectId, String materialType, MultipartFile file) {
        // 1. Verify subject existence
        if (subjectRepository.findById(subjectId).isEmpty()) {
            throw new ResourceNotFoundException("Subject not found with id: " + subjectId);
        }

        // 2. Validate PDF or PPT/PPTX strictly (size, extension, content type, magic bytes)
        FileValidationUtil.validateDocument(file);

        // 3. Store file securely on disk
        String storedFilePath = storageService.store(file);
        String cleanOriginalName = FileValidationUtil.sanitizeFileName(file.getOriginalFilename());

        Long currentAdminId = SecurityUtils.getCurrentUserId();

        // 4. Save metadata in MySQL
        StudyMaterial material = new StudyMaterial();
        material.setTitle(title.trim());
        material.setDescription(description);
        material.setSubjectId(subjectId);
        material.setMaterialType(materialType != null && !materialType.isBlank() ? materialType.trim() : "FACULTY_MATERIAL");
        material.setFileName(cleanOriginalName);
        material.setStoredFilePath(storedFilePath);
        material.setFileSize(file.getSize());
        material.setUploadedBy(currentAdminId);

        StudyMaterial saved = studyMaterialRepository.save(material);
        log.info("Admin {} successfully uploaded material id: {} ('{}', type: {})",
                currentAdminId, saved.getId(), saved.getTitle(), saved.getMaterialType());

        return StudyMaterialResponse.fromStudyMaterial(saved);
    }

    @Override
    public StudyMaterialResponse getMaterialById(Long id) {
        StudyMaterial material = getMaterialEntity(id);
        validateStudentAccess(material, id, "metadata view");
        return StudyMaterialResponse.fromStudyMaterial(material);
    }

    @Override
    public List<StudyMaterialResponse> listMaterials(Long branchId, Long semesterId, Long subjectId, String search, String materialType) {
        return studyMaterialRepository.findAll(branchId, semesterId, subjectId, search, materialType)
                .stream()
                .map(StudyMaterialResponse::fromStudyMaterial)
                .toList();
    }

    @Override
    public List<StudyMaterialResponse> listMaterialsForCurrentStudent(Long subjectId, String search, String materialType) {
        CustomUserDetails student = SecurityUtils.getRequiredCurrentUserDetails();
        return studyMaterialRepository.findAll(student.getBranchId(), student.getSemesterId(), subjectId, search, materialType)
                .stream()
                .map(StudyMaterialResponse::fromStudyMaterial)
                .toList();
    }

    @Override
    @Transactional
    public StudyMaterialResponse updateMetadata(Long id, StudyMaterialUpdateRequest request) {
        StudyMaterial existing = getMaterialEntity(id);

        if (subjectRepository.findById(request.subjectId()).isEmpty()) {
            throw new ResourceNotFoundException("Subject not found with id: " + request.subjectId());
        }

        studyMaterialRepository.updateMetadata(id, request.title(), request.description(), request.subjectId(), request.materialType());
        log.info("Updated metadata for material id: {}", id);

        return getMaterialById(id);
    }

    @Override
    @Transactional
    public void deleteMaterial(Long id) {
        StudyMaterial material = getMaterialEntity(id);
        String filePath = material.getStoredFilePath();

        // Remove from database
        studyMaterialRepository.deleteById(id);

        // Remove physical file from disk
        storageService.delete(filePath);
        log.info("Deleted study material id: {} and removed file at '{}'", id, filePath);
    }

    @Override
    public StudyMaterial getMaterialEntity(Long id) {
        return studyMaterialRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Study material not found with id: " + id));
    }

    @Override
    public Resource downloadMaterial(Long id) {
        StudyMaterial material = getMaterialEntity(id);
        validateStudentAccess(material, id, "download");
        return storageService.loadAsResource(material.getStoredFilePath());
    }

    private void validateStudentAccess(StudyMaterial material, Long materialId, String action) {
        CustomUserDetails currentUser = SecurityUtils.getRequiredCurrentUserDetails();

        // Enforce branch and semester verification for students
        if (currentUser.getRole() == Role.STUDENT) {
            boolean branchMatches = Objects.equals(currentUser.getBranchId(), material.getBranchId());
            boolean semesterMatches = Objects.equals(currentUser.getSemesterId(), material.getSemesterId());

            if (!branchMatches || !semesterMatches) {
                log.warn("Student {} attempted unauthorized {} of material id {} outside their branch/semester",
                        currentUser.getUsername(), action, materialId);
                throw new ForbiddenException("Access denied: You are only permitted to access materials for your enrolled branch and semester.");
            }
        }
    }
}
