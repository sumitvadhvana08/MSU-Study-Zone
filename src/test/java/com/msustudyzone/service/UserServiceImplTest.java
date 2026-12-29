package com.msustudyzone.service;

import com.msustudyzone.dto.RegisterRequest;
import com.msustudyzone.dto.UpdateProfileRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.Branch;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.Semester;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.SemesterRepository;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for UserServiceImpl branch/semester validation.
 */
class UserServiceImplTest {

    private UserRepository userRepository;
    private BranchRepository branchRepository;
    private SemesterRepository semesterRepository;
    private PasswordEncoder passwordEncoder;
    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        branchRepository = mock(BranchRepository.class);
        semesterRepository = mock(SemesterRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new UserServiceImpl(userRepository, branchRepository, semesterRepository, passwordEncoder);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Should reject registration when branch does not exist")
    void shouldRejectMissingBranchOnRegister() {
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(branchRepository.findById(99L)).thenReturn(Optional.empty());

        RegisterRequest req = new RegisterRequest("Test User", "new@example.com", "StrongPass1", 99L, 1L);
        assertThrows(ResourceNotFoundException.class, () -> service.registerStudent(req));
    }

    @Test
    @DisplayName("Should reject registration when semester belongs to a different branch")
    void shouldRejectMismatchedBranchAndSemesterOnRegister() {
        Branch branch = new Branch();
        branch.setId(1L);
        Semester sem = new Semester();
        sem.setId(10L);
        sem.setBranchId(2L);
        sem.setSemesterNumber(3);

        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepository.findById(10L)).thenReturn(Optional.of(sem));

        RegisterRequest req = new RegisterRequest("Test User", "new@example.com", "StrongPass1", 1L, 10L);
        assertThrows(BadRequestException.class, () -> service.registerStudent(req));
    }

    @Test
    @DisplayName("Should reject profile update when semester does not belong to selected branch")
    void shouldRejectMismatchedBranchAndSemesterOnUpdateProfile() {
        User existing = new User();
        existing.setId(5L);
        existing.setEmail("student@example.com");
        existing.setRole(Role.STUDENT);
        existing.setActive(true);
        existing.setPasswordHash("hash");

        CustomUserDetails principal = new CustomUserDetails(existing);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        Branch branch = new Branch();
        branch.setId(1L);
        Semester sem = new Semester();
        sem.setId(20L);
        sem.setBranchId(3L);
        sem.setSemesterNumber(5);

        when(userRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepository.findById(20L)).thenReturn(Optional.of(sem));

        UpdateProfileRequest req = new UpdateProfileRequest("Updated Name", 1L, 20L);
        assertThrows(BadRequestException.class, () -> service.updateProfile(5L, req));
    }

    @Test
    @DisplayName("Should register student when branch and semester match")
    void shouldRegisterValidStudent() {
        Branch branch = new Branch();
        branch.setId(1L);
        Semester sem = new Semester();
        sem.setId(2L);
        sem.setBranchId(1L);
        sem.setSemesterNumber(3);

        when(userRepository.existsByEmail("valid@example.com")).thenReturn(false);
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepository.findById(2L)).thenReturn(Optional.of(sem));
        when(passwordEncoder.encode("ValidPass1")).thenReturn("hashed-pw");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });

        UserResponse res = service.registerStudent(
                new RegisterRequest("  Alice  ", "  Valid@Example.com  ", "ValidPass1", 1L, 2L)
        );
        assertEquals(42L, res.id());
        assertEquals("Alice", res.fullName());
        assertEquals("valid@example.com", res.email());
        verify(userRepository).save(any(User.class));
    }
}
