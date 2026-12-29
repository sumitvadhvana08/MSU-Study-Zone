package com.msustudyzone.controller;

import com.msustudyzone.dto.BranchResponse;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.exception.GlobalExceptionHandler;
import com.msustudyzone.model.Role;
import com.msustudyzone.service.BranchService;
import com.msustudyzone.service.SemesterService;
import com.msustudyzone.service.SubjectService;
import com.msustudyzone.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Standalone MockMvc tests for PublicCatalogController and AdminStudentController.
 */
class ControllerBehaviorTest {

    @Test
    void publicBranchesReturnsJsonList() throws Exception {
        BranchService branchService = mock(BranchService.class);
        when(branchService.getAllBranches()).thenReturn(List.of(
                new BranchResponse(1L, "Computer Science & Engineering", "FTE", LocalDateTime.now())
        ));

        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new PublicCatalogController(branchService, mock(SemesterService.class), mock(SubjectService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(get("/api/public/branches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].name").value("Computer Science & Engineering"));
    }

    @Test
    void publicBranchesReturns503WhenDatabaseUnavailable() throws Exception {
        BranchService branchService = mock(BranchService.class);
        when(branchService.getAllBranches()).thenThrow(
                new CannotGetJdbcConnectionException("Failed", new SQLException("Connection refused"))
        );

        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new PublicCatalogController(branchService, mock(SemesterService.class), mock(SubjectService.class)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(get("/api/public/branches"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Database is currently unavailable. Please verify DB_URL, DB_USERNAME, DB_PASSWORD, and SSL settings."));
    }

    @Test
    void adminGetStudentByIdRejectsAdminAccounts() throws Exception {
        UserService userService = mock(UserService.class);
        when(userService.getUserById(1L)).thenReturn(new UserResponse(
                1L, "Admin", "admin@example.com", Role.ADMIN, null, null, null, null, true, null, "LOCAL", LocalDateTime.now()
        ));
        when(userService.getUserById(2L)).thenReturn(new UserResponse(
                2L, "Student", "student@example.com", Role.STUDENT, 1L, "CSE", 1L, 3, true, null, "LOCAL", LocalDateTime.now()
        ));

        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new AdminStudentController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mvc.perform(get("/api/admin/students/1"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/admin/students/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("STUDENT"));
    }
}
