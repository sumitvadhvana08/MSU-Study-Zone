package com.msustudyzone.model;

import java.time.LocalDateTime;

/**
 * Domain entity tracking a student's completion status for a syllabus unit.
 */
public class StudentProgress {

    private Long id;
    private Long studentId;
    private Long unitId;
    private boolean completed;
    private LocalDateTime completedAt;

    public StudentProgress() {
    }

    public StudentProgress(Long id, Long studentId, Long unitId, boolean completed, LocalDateTime completedAt) {
        this.id = id;
        this.studentId = studentId;
        this.unitId = unitId;
        this.completed = completed;
        this.completedAt = completedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getUnitId() {
        return unitId;
    }

    public void setUnitId(Long unitId) {
        this.unitId = unitId;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }
}
