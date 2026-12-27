package com.msustudyzone.model;

import java.time.LocalDateTime;

/**
 * Domain entity representing an academic course/subject mapped to a branch and semester.
 */
public class Subject {

    private Long id;
    private String name;
    private String code;
    private Long branchId;
    private String branchName;
    private Long semesterId;
    private Integer semesterNumber;
    private LocalDateTime createdAt;

    public Subject() {
    }

    public Subject(Long id, String name, String code, Long branchId, String branchName,
                   Long semesterId, Integer semesterNumber, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.branchId = branchId;
        this.branchName = branchName;
        this.semesterId = semesterId;
        this.semesterNumber = semesterNumber;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
