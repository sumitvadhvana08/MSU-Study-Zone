package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.TimetableResponse;
import com.msustudyzone.model.DayOfWeek;
import com.msustudyzone.service.TimetableService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoint for authenticated students to view their branch and semester lecture timetable.
 */
@RestController
@RequestMapping("/api/student/timetable")
public class StudentTimetableController {

    private final TimetableService timetableService;

    public StudentTimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    /**
     * Retrieves the timetable schedule for the student's enrolled branch and semester.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<TimetableResponse>>> getStudentTimetable(
            @RequestParam(required = false) DayOfWeek dayOfWeek) {
        List<TimetableResponse> timetable = timetableService.getStudentTimetable(dayOfWeek);
        return ResponseEntity.ok(ApiResponse.success(timetable));
    }
}
