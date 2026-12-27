package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.StudentDashboardResponse;
import com.msustudyzone.security.SecurityUtils;
import com.msustudyzone.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint providing personal dashboard data for the authenticated student.
 */
@RestController
@RequestMapping("/api/student/dashboard")
public class StudentDashboardController {

    private final DashboardService dashboardService;

    public StudentDashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * Retrieves personal student dashboard data: profile info, enrolled subjects,
     * recent study materials, upcoming lectures, and syllabus progress percentage.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<StudentDashboardResponse>> getStudentDashboard() {
        Long studentId = SecurityUtils.getCurrentUserId();
        StudentDashboardResponse dashboard = dashboardService.getStudentDashboard(studentId);
        return ResponseEntity.ok(ApiResponse.success(dashboard));
    }
}
