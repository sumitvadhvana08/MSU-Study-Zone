package com.msustudyzone.dto;

import java.time.LocalDateTime;

/**
 * Representation of a syllabus unit with student completion state.
 */
public record UnitProgressResponse(
        Long unitId,
        Integer unitNumber,
        String unitTitle,
        boolean completed,
        LocalDateTime completedAt
) {}
