package com.msustudyzone.dto;

import com.msustudyzone.model.DayOfWeek;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Payload for scheduling a timetable lecture.
 */
public record TimetableRequest(
        @NotNull(message = "Branch selection is required")
        Long branchId,

        @NotNull(message = "Semester selection is required")
        Long semesterId,

        @NotNull(message = "Subject selection is required")
        Long subjectId,

        @NotNull(message = "Day of week is required")
        DayOfWeek dayOfWeek,

        LocalDate lectureDate,

        @NotNull(message = "Start time is required")
        LocalTime startTime,

        @NotNull(message = "End time is required")
        LocalTime endTime,

        @NotBlank(message = "Classroom is required")
        @Size(max = 50, message = "Classroom identifier cannot exceed 50 characters")
        String classroom,

        @Size(max = 100, message = "Faculty name cannot exceed 100 characters")
        String facultyName
) {}
