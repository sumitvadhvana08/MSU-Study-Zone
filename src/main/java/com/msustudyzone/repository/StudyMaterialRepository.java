package com.msustudyzone.repository;

import com.msustudyzone.model.StudyMaterial;

import java.util.List;
import java.util.Optional;

/**
 * Data access interface for StudyMaterial records.
 */
public interface StudyMaterialRepository {

    Optional<StudyMaterial> findById(Long id);

    List<StudyMaterial> findAll(Long branchId, Long semesterId, Long subjectId, String search, String materialType);

    List<StudyMaterial> findRecent(int limit);

    List<StudyMaterial> findRecentByBranchAndSemester(Long branchId, Long semesterId, int limit);

    StudyMaterial save(StudyMaterial material);

    void updateMetadata(Long id, String title, String description, Long subjectId, String materialType);

    void deleteById(Long id);

    long countMaterials();
}
