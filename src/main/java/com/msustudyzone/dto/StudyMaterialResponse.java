package com.msustudyzone.dto;

import com.msustudyzone.model.StudyMaterial;

import java.time.LocalDateTime;

/**
 * Public representation of an uploaded study material document.
 */
public record StudyMaterialResponse(
        Long id,
        String title,
        String description,
        Long subjectId,
        String materialType,
        String subjectName,
        String subjectCode,
        Long branchId,
        String branchName,
        Long semesterId,
        Integer semesterNumber,
        String fileName,
        Long fileSize,
        Long uploadedBy,
        String uploaderName,
        LocalDateTime uploadedAt
) {
    public static StudyMaterialResponse fromStudyMaterial(StudyMaterial m) {
        return new StudyMaterialResponse(
                m.getId(),
                m.getTitle(),
                m.getDescription(),
                m.getSubjectId(),
                m.getMaterialType() != null ? m.getMaterialType() : "FACULTY_MATERIAL",
                m.getSubjectName(),
                m.getSubjectCode(),
                m.getBranchId(),
                m.getBranchName(),
                m.getSemesterId(),
                m.getSemesterNumber(),
                m.getFileName(),
                m.getFileSize(),
                m.getUploadedBy(),
                m.getUploaderName(),
                m.getUploadedAt()
        );
    }
}
