package com.msustudyzone.model;

import java.time.LocalDateTime;

/**
 * Domain entity representing an instructional syllabus unit of an academic subject.
 */
public class SyllabusUnit {

    private Long id;
    private Long subjectId;
    private Integer unitNumber;
    private String unitTitle;
    private LocalDateTime createdAt;

    // Joined fields
    private String subjectName;
    private String subjectCode;

    public SyllabusUnit() {
    }

    public SyllabusUnit(Long id, Long subjectId, Integer unitNumber, String unitTitle, LocalDateTime createdAt) {
        this.id = id;
        this.subjectId = subjectId;
        this.unitNumber = unitNumber;
        this.unitTitle = unitTitle;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(Long subjectId) {
        this.subjectId = subjectId;
    }

    public Integer getUnitNumber() {
        return unitNumber;
    }

    public void setUnitNumber(Integer unitNumber) {
        this.unitNumber = unitNumber;
    }

    public String getUnitTitle() {
        return unitTitle;
    }

    public void setUnitTitle(String unitTitle) {
        this.unitTitle = unitTitle;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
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
}
