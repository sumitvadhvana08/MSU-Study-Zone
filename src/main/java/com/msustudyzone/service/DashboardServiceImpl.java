package com.msustudyzone.service;

import com.msustudyzone.dto.AdminDashboardResponse;
import com.msustudyzone.dto.StudentDashboardResponse;
import com.msustudyzone.dto.StudyMaterialResponse;
import com.msustudyzone.dto.SubjectResponse;
import com.msustudyzone.dto.TimetableResponse;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.DayOfWeek;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.StudyMaterialRepository;
import com.msustudyzone.repository.SubjectRepository;
import com.msustudyzone.repository.TimetableRepository;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * Business service implementation aggregating dashboard metrics for administrators and students.
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardServiceImpl.class);

    private final UserRepository userRepository;
    private final BranchRepository branchRepository;
    private final SubjectRepository subjectRepository;
    private final StudyMaterialRepository studyMaterialRepository;
    private final TimetableRepository timetableRepository;
    private final JdbcTemplate jdbcTemplate;

    public DashboardServiceImpl(UserRepository userRepository,
                                BranchRepository branchRepository,
                                SubjectRepository subjectRepository,
                                StudyMaterialRepository studyMaterialRepository,
                                TimetableRepository timetableRepository,
                                JdbcTemplate jdbcTemplate) {
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.subjectRepository = subjectRepository;
        this.studyMaterialRepository = studyMaterialRepository;
        this.timetableRepository = timetableRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public AdminDashboardResponse getAdminDashboardStats() {
        // Combine all 5 summary counts into a single SQL round trip
        long[] counts = jdbcTemplate.queryForObject(
                """
                SELECT
                    (SELECT COUNT(1) FROM users WHERE role = 'STUDENT') AS students,
                    (SELECT COUNT(1) FROM branches) AS branches,
                    (SELECT COUNT(1) FROM subjects) AS subjects,
                    (SELECT COUNT(1) FROM study_materials) AS materials,
                    (SELECT COUNT(1) FROM timetable) AS timetable_entries
                """,
                (rs, rowNum) -> new long[]{
                        rs.getLong("students"),
                        rs.getLong("branches"),
                        rs.getLong("subjects"),
                        rs.getLong("materials"),
                        rs.getLong("timetable_entries")
                }
        );

        long totalStudents = counts != null ? counts[0] : 0L;
        long totalBranches = counts != null ? counts[1] : 0L;
        long totalSubjects = counts != null ? counts[2] : 0L;
        long totalMaterials = counts != null ? counts[3] : 0L;
        long totalTimetableEntries = counts != null ? counts[4] : 0L;

        List<StudyMaterialResponse> recentUploads = studyMaterialRepository.findRecent(5)
                .stream()
                .map(StudyMaterialResponse::fromStudyMaterial)
                .toList();

        List<UserResponse> recentStudents = userRepository.findRecentStudents(5)
                .stream()
                .map(UserResponse::fromUser)
                .toList();

        log.debug("Compiled admin dashboard stats: {} students, {} branches, {} subjects, {} materials",
                totalStudents, totalBranches, totalSubjects, totalMaterials);

        return new AdminDashboardResponse(
                totalStudents,
                totalBranches,
                totalSubjects,
                totalMaterials,
                totalTimetableEntries,
                recentUploads,
                recentStudents
        );
    }

    @Override
    public StudentDashboardResponse getStudentDashboard(Long studentId) {
        SecurityUtils.validateOwnershipOrAdmin(studentId);

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));

        UserResponse profile = UserResponse.fromUser(student);

        if (student.getBranchId() == null || student.getSemesterId() == null) {
            return new StudentDashboardResponse(
                    profile,
                    Collections.emptyList(),
                    Collections.emptyList(),
                    Collections.emptyList()
            );
        }

        Long branchId = student.getBranchId();
        Long semesterId = student.getSemesterId();

        // 1. Enrolled subjects
        List<SubjectResponse> subjects = subjectRepository.findByBranchIdAndSemesterId(branchId, semesterId)
                .stream()
                .map(SubjectResponse::fromSubject)
                .toList();

        // 2. Recent materials (top 5 directly in SQL)
        List<StudyMaterialResponse> recentMaterials = studyMaterialRepository.findRecentByBranchAndSemester(branchId, semesterId, 5)
                .stream()
                .map(StudyMaterialResponse::fromStudyMaterial)
                .toList();

        // 3. Timetable (only today's lectures)
        DayOfWeek today = resolveCurrentDayOfWeek();
        List<TimetableResponse> upcomingTimetable = timetableRepository.findByBranchAndSemester(branchId, semesterId, today)
                .stream()
                .map(TimetableResponse::fromTimetable)
                .toList();

        log.debug("Compiled student dashboard for id: {}", studentId);

        return new StudentDashboardResponse(
                profile,
                subjects,
                recentMaterials,
                upcomingTimetable
        );
    }

    private DayOfWeek resolveCurrentDayOfWeek() {
        java.time.DayOfWeek jvmDay = LocalDate.now().getDayOfWeek();
        try {
            return DayOfWeek.valueOf(jvmDay.name());
        } catch (IllegalArgumentException e) {
            return DayOfWeek.MONDAY;
        }
    }
}
