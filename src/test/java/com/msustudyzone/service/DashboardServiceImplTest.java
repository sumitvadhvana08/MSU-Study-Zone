package com.msustudyzone.service;

import com.msustudyzone.dto.StudentDashboardResponse;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.StudyMaterialRepository;
import com.msustudyzone.repository.SubjectRepository;
import com.msustudyzone.repository.TimetableRepository;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for DashboardServiceImpl SQL-limited recent materials and timetable fallback.
 */
class DashboardServiceImplTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void studentDashboardLimitsRecentMaterialsAndTimetableInSql() {
        UserRepository userRepo = mock(UserRepository.class);
        BranchRepository branchRepo = mock(BranchRepository.class);
        SubjectRepository subjectRepo = mock(SubjectRepository.class);
        StudyMaterialRepository materialRepo = mock(StudyMaterialRepository.class);
        TimetableRepository timetableRepo = mock(TimetableRepository.class);
        JdbcTemplate jdbcTemplate = new JdbcTemplate();

        DashboardServiceImpl service = new DashboardServiceImpl(
                userRepo, branchRepo, subjectRepo, materialRepo, timetableRepo, jdbcTemplate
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

        StudentDashboardResponse res = service.getStudentDashboard(5L);

        assertEquals(0, res.recentMaterials().size());
        assertEquals(0, res.upcomingTimetable().size());
        verify(materialRepo).findRecentByBranchAndSemester(1L, 3L, 5);
        verify(timetableRepo, never()).findUpcomingByBranchAndSemester(any(), any(), any(Integer.class));
    }
}
