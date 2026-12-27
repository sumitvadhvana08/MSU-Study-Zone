package com.msustudyzone.model;

import java.time.LocalDateTime;

/**
 * Domain entity representing an uploaded study material (PDF metadata and storage reference).
 */
public class StudyMaterial {

    private Long id;
    private String title;
    private String description;
    private Long subjectId;
    private String materialType = "FACULTY_MATERIAL";
    private String fileName;
    private String storedFilePath;
    private Long fileSize;
    private Long uploadedBy;
    private LocalDateTime uploadedAt;

    // Joined fields for display and authorization
    private String subjectName;
    private String subjectCode;
    private Long branchId;
    private String branchName;
    private Long semesterId;
    private Integer semesterNumber;
    private String uploaderName;

    public StudyMaterial() {
    }

    public StudyMaterial(Long id, String title, String description, Long subjectId,
                         String fileName, String storedFilePath, Long fileSize,
                         Long uploadedBy, LocalDateTime uploadedAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.subjectId = subjectId;
        this.fileName = fileName;
        this.storedFilePath = storedFilePath;
        this.fileSize = fileSize;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = uploadedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(Long subjectId) {
        this.subjectId = subjectId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getStoredFilePath() {
        return storedFilePath;
    }

    public void setStoredFilePath(String storedFilePath) {
        this.storedFilePath = storedFilePath;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public Long getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(Long uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public void setSubjectCode(String subjectCode) {
        this.subjectCode = subjectCode;
    }

    public Long getBranchId() {
        return branchId;
    }

    public void setBranchId(Long branchId) {
        this.branchId = branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }

    public Integer getSemesterNumber() {
        return semesterNumber;
    }

    public void setSemesterNumber(Integer semesterNumber) {
        this.semesterNumber = semesterNumber;
    }

    public String getUploaderName() {
        return uploaderName;
    }

    public void setUploaderName(String uploaderName) {
        this.uploaderName = uploaderName;
    }

    public String getMaterialType() {
        return materialType;
    }

    public void setMaterialType(String materialType) {
        this.materialType = materialType != null ? materialType : "FACULTY_MATERIAL";
    }
}
