package com.msustudyzone.service;

import com.msustudyzone.dto.StudentDashboardResponse;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.StudentProgressRepository;
import com.msustudyzone.repository.StudyMaterialRepository;
import com.msustudyzone.repository.SubjectRepository;
import com.msustudyzone.repository.SyllabusUnitRepository;
import com.msustudyzone.repository.TimetableRepository;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for DashboardServiceImpl scoped progress calculation and SQL-limited recent materials.
 */
class DashboardServiceImplTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void studentDashboardScopesProgressAndLimitsRecentMaterialsInRepository() {
        UserRepository userRepo = mock(UserRepository.class);
        BranchRepository branchRepo = mock(BranchRepository.class);
        SubjectRepository subjectRepo = mock(SubjectRepository.class);
        StudyMaterialRepository materialRepo = mock(StudyMaterialRepository.class);
        TimetableRepository timetableRepo = mock(TimetableRepository.class);
        SyllabusUnitRepository unitRepo = mock(SyllabusUnitRepository.class);
        StudentProgressRepository progressRepo = mock(StudentProgressRepository.class);

        DashboardServiceImpl service = new DashboardServiceImpl(
                userRepo, branchRepo, subjectRepo, materialRepo, timetableRepo, unitRepo, progressRepo
        );

        User student = new User();
        student.setId(5L);
        student.setFullName("Student Five");
        student.setEmail("five@example.com");
        student.setPasswordHash("hash");
        student.setRole(Role.STUDENT);
        student.setBranchId(1L);
        student.setSemesterId(3L);
        student.setActive(true);

        CustomUserDetails principal = new CustomUserDetails(student);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        when(userRepo.findById(5L)).thenReturn(Optional.of(student));
        when(subjectRepo.findByBranchIdAndSemesterId(1L, 3L)).thenReturn(List.of());
        when(materialRepo.findRecentByBranchAndSemester(1L, 3L, 5)).thenReturn(List.of());
        when(timetableRepo.findByBranchAndSemester(eq(1L), eq(3L), any())).thenReturn(List.of());
        when(progressRepo.countTotalUnitsForBranchAndSemester(1L, 3L)).thenReturn(4);
        when(progressRepo.countCompletedUnitsForBranchAndSemester(5L, 1L, 3L)).thenReturn(2);

        StudentDashboardResponse res = service.getStudentDashboard(5L);

        assertEquals(4, res.totalUnits());
        assertEquals(2, res.completedUnits());
        assertEquals(50.0, res.overallCompletionPercentage());
        verify(materialRepo).findRecentByBranchAndSemester(1L, 3L, 5);
        verify(progressRepo).countCompletedUnitsForBranchAndSemester(5L, 1L, 3L);
    }
}
