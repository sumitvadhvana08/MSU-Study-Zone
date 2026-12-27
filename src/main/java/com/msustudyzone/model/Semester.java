package com.msustudyzone.model;

import java.time.LocalDateTime;

/**
 * Domain entity representing an academic semester associated with a branch.
 */
public class Semester {

    private Long id;
    private Integer semesterNumber;
    private Long branchId;
    private String branchName; // Joined for display convenience
    private LocalDateTime createdAt;

    public Semester() {
    }

    public Semester(Long id, Integer semesterNumber, Long branchId, String branchName, LocalDateTime createdAt) {
        this.id = id;
        this.semesterNumber = semesterNumber;
        this.branchId = branchId;
        this.branchName = branchName;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getSemesterNumber() {
        return semesterNumber;
    }

    public void setSemesterNumber(Integer semesterNumber) {
        this.semesterNumber = semesterNumber;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
