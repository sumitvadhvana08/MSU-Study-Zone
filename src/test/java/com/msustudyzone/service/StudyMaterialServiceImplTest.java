package com.msustudyzone.service;

import com.msustudyzone.dto.StudyMaterialResponse;
import com.msustudyzone.exception.ForbiddenException;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.StudyMaterial;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.StudyMaterialRepository;
import com.msustudyzone.repository.SubjectRepository;
import com.msustudyzone.security.CustomUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests verifying branch and semester access control on StudyMaterialServiceImpl.getMaterialById.
 */
class StudyMaterialServiceImplTest {

    private StudyMaterialRepository studyMaterialRepository;
    private SubjectRepository subjectRepository;
    private StorageService storageService;
    private StudyMaterialServiceImpl service;

    @BeforeEach
    void setUp() {
        studyMaterialRepository = mock(StudyMaterialRepository.class);
        subjectRepository = mock(SubjectRepository.class);
        storageService = mock(StorageService.class);
        service = new StudyMaterialServiceImpl(studyMaterialRepository, subjectRepository, storageService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Student in matching branch and semester can view material metadata")
    void studentCanReadOwnMaterialMetadata() {
        authenticateAs(Role.STUDENT, 1L, 2L);
        when(studyMaterialRepository.findById(10L)).thenReturn(Optional.of(material(10L, 1L, 2L)));

        StudyMaterialResponse response = service.getMaterialById(10L);
        assertEquals(10L, response.id());
    }

    @Test
    @DisplayName("Student in different branch cannot view material metadata")
    void studentBlockedFromOtherBranchMetadata() {
        authenticateAs(Role.STUDENT, 2L, 2L);
        when(studyMaterialRepository.findById(10L)).thenReturn(Optional.of(material(10L, 1L, 2L)));

        assertThrows(ForbiddenException.class, () -> service.getMaterialById(10L));
    }

    @Test
    @DisplayName("Student in different semester cannot view material metadata")
    void studentBlockedFromOtherSemesterMetadata() {
        authenticateAs(Role.STUDENT, 1L, 3L);
        when(studyMaterialRepository.findById(10L)).thenReturn(Optional.of(material(10L, 1L, 2L)));

        assertThrows(ForbiddenException.class, () -> service.getMaterialById(10L));
    }

    @Test
    @DisplayName("Admin can view material metadata for any branch and semester")
    void adminCanReadAnyMaterialMetadata() {
        authenticateAs(Role.ADMIN, null, null);
        when(studyMaterialRepository.findById(10L)).thenReturn(Optional.of(material(10L, 1L, 2L)));

        StudyMaterialResponse response = service.getMaterialById(10L);
        assertEquals(10L, response.id());
    }

    private void authenticateAs(Role role, Long branchId, Long semesterId) {
        User user = new User();
        user.setId(role == Role.ADMIN ? 1L : 2L);
        user.setFullName("Test User");
        user.setEmail(role == Role.ADMIN ? "admin@example.com" : "student@example.com");
        user.setPasswordHash("hash");
        user.setRole(role);
        user.setBranchId(branchId);
        user.setSemesterId(semesterId);
        user.setActive(true);

        CustomUserDetails principal = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private StudyMaterial material(Long id, Long branchId, Long semesterId) {
        StudyMaterial m = new StudyMaterial();
        m.setId(id);
        m.setTitle("Unit 1 Notes");
        m.setSubjectId(5L);
        m.setBranchId(branchId);
        m.setSemesterId(semesterId);
        m.setFileName("unit1.pdf");
        m.setStoredFilePath("abc.pdf");
        m.setFileSize(1024L);
        m.setUploadedBy(1L);
        return m;
    }
}
