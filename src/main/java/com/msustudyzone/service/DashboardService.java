package com.msustudyzone.service;

import com.msustudyzone.dto.AdminDashboardResponse;
import com.msustudyzone.dto.StudentDashboardResponse;

/**
 * Service aggregating metrics and overview data for admin and student dashboards.
 */
public interface DashboardService {

    AdminDashboardResponse getAdminDashboardStats();

    StudentDashboardResponse getStudentDashboard(Long studentId);
}
