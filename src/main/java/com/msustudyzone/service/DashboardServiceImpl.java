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
import com.msustudyzone.repository.SemesterRepository;
import com.msustudyzone.repository.StudentProgressRepository;
import com.msustudyzone.repository.StudyMaterialRepository;
import com.msustudyzone.repository.SubjectRepository;
import com.msustudyzone.repository.SyllabusUnitRepository;
import com.msustudyzone.repository.TimetableRepository;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    private final SemesterRepository semesterRepository;
    private final SubjectRepository subjectRepository;
    private final StudyMaterialRepository studyMaterialRepository;
    private final TimetableRepository timetableRepository;
    private final SyllabusUnitRepository syllabusUnitRepository;
    private final StudentProgressRepository studentProgressRepository;

    public DashboardServiceImpl(UserRepository userRepository,
                                BranchRepository branchRepository,
                                SemesterRepository semesterRepository,
                                SubjectRepository subjectRepository,
                                StudyMaterialRepository studyMaterialRepository,
                                TimetableRepository timetableRepository,
                                SyllabusUnitRepository syllabusUnitRepository,
                                StudentProgressRepository studentProgressRepository) {
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
        this.semesterRepository = semesterRepository;
        this.subjectRepository = subjectRepository;
        this.studyMaterialRepository = studyMaterialRepository;
        this.timetableRepository = timetableRepository;
        this.syllabusUnitRepository = syllabusUnitRepository;
        this.studentProgressRepository = studentProgressRepository;
    }

    @Override
    public AdminDashboardResponse getAdminDashboardStats() {
        long totalStudents = userRepository.countStudents();
        long totalBranches = branchRepository.countBranches();
        long totalSubjects = subjectRepository.countSubjects();
        long totalMaterials = studyMaterialRepository.countMaterials();
        long totalTimetableEntries = timetableRepository.countTimetableEntries();
        long totalSyllabusUnits = syllabusUnitRepository.countUnits();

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
                totalSyllabusUnits,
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
                    Collections.emptyList(),
                    0,
                    0,
                    0.0
            );
        }

        Long branchId = student.getBranchId();
        Long semesterId = student.getSemesterId();

        // 1. Enrolled subjects
        List<SubjectResponse> subjects = subjectRepository.findByBranchIdAndSemesterId(branchId, semesterId)
                .stream()
                .map(SubjectResponse::fromSubject)
                .toList();

        // 2. Recent materials (top 5 for student's branch & semester)
        List<StudyMaterialResponse> recentMaterials = studyMaterialRepository.findAll(branchId, semesterId, null, null, null)
                .stream()
                .limit(5)
                .map(StudyMaterialResponse::fromStudyMaterial)
                .toList();

        // 3. Timetable (today's schedule if available, else upcoming weekly entries)
        DayOfWeek today = resolveCurrentDayOfWeek();
        List<TimetableResponse> upcomingTimetable = timetableRepository.findByBranchAndSemester(branchId, semesterId, today)
                .stream()
                .map(TimetableResponse::fromTimetable)
                .toList();

        if (upcomingTimetable.isEmpty()) {
            upcomingTimetable = timetableRepository.findByBranchAndSemester(branchId, semesterId, null)
                    .stream()
                    .limit(5)
                    .map(TimetableResponse::fromTimetable)
                    .toList();
        }

        // 4. Progress metrics
        int totalUnits = studentProgressRepository.countTotalUnitsForBranchAndSemester(branchId, semesterId);
        int completedUnits = studentProgressRepository.countCompletedUnitsByStudent(studentId);

        double percentage = totalUnits > 0 ? ((double) completedUnits / totalUnits) * 100.0 : 0.0;
        percentage = Math.round(percentage * 10.0) / 10.0;

        log.debug("Compiled student dashboard for id: {} with {}% syllabus completion", studentId, percentage);

        return new StudentDashboardResponse(
                profile,
                subjects,
                recentMaterials,
                upcomingTimetable,
                totalUnits,
                completedUnits,
                percentage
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
