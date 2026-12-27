package com.msustudyzone.dto;

import com.msustudyzone.model.DayOfWeek;
import com.msustudyzone.model.TimetableEntry;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Public representation of a scheduled timetable entry.
 */
public record TimetableResponse(
        Long id,
        Long branchId,
        String branchName,
        Long semesterId,
        Integer semesterNumber,
        Long subjectId,
        String subjectName,
        String subjectCode,
        DayOfWeek dayOfWeek,
        LocalDate lectureDate,
        LocalTime startTime,
        LocalTime endTime,
        String classroom,
        String facultyName,
        LocalDateTime createdAt
) {
    public static TimetableResponse fromTimetable(TimetableEntry t) {
        return new TimetableResponse(
                t.getId(),
                t.getBranchId(),
                t.getBranchName(),
                t.getSemesterId(),
                t.getSemesterNumber(),
                t.getSubjectId(),
                t.getSubjectName(),
                t.getSubjectCode(),
                t.getDayOfWeek(),
                t.getLectureDate(),
                t.getStartTime(),
                t.getEndTime(),
                t.getClassroom(),
                t.getFacultyName(),
                t.getCreatedAt()
        );
    }
}
