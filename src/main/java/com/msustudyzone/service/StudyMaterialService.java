package com.msustudyzone.service;

import com.msustudyzone.dto.StudyMaterialResponse;
import com.msustudyzone.dto.StudyMaterialUpdateRequest;
import com.msustudyzone.model.StudyMaterial;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Service managing study materials upload, search, download authorization, and lifecycle.
 */
public interface StudyMaterialService {

    StudyMaterialResponse uploadMaterial(String title, String description, Long subjectId, String materialType, MultipartFile file);

    StudyMaterialResponse getMaterialById(Long id);

    List<StudyMaterialResponse> listMaterials(Long branchId, Long semesterId, Long subjectId, String search, String materialType);

    List<StudyMaterialResponse> listMaterialsForCurrentStudent(Long subjectId, String search, String materialType);

    StudyMaterialResponse updateMetadata(Long id, StudyMaterialUpdateRequest request);

    void deleteMaterial(Long id);

    StudyMaterial getMaterialEntity(Long id);

    Resource downloadMaterial(Long id);
}
