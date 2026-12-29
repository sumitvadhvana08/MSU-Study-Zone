package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.ToggleActiveRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.Role;
import com.msustudyzone.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administrative endpoints for managing student accounts.
 */
@RestController
@RequestMapping("/api/admin/students")
public class AdminStudentController {

    private final UserService userService;

    public AdminStudentController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Lists all registered students with optional search filter.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> listStudents(
            @RequestParam(required = false) String search) {
        List<UserResponse> students = userService.listStudents(search);
        return ResponseEntity.ok(ApiResponse.success(students));
    }

    /**
     * Retrieves specific student profile by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getStudentById(@PathVariable Long id) {
        UserResponse student = userService.getUserById(id);
        if (student.role() != Role.STUDENT) {
            throw new ResourceNotFoundException("Student not found with id: " + id);
        }
        return ResponseEntity.ok(ApiResponse.success(student));
    }

    /**
     * Activates or deactivates a student account.
     */
    @PatchMapping("/{id}/active")
    public ResponseEntity<ApiResponse<UserResponse>> toggleActive(
            @PathVariable Long id,
            @Valid @RequestBody ToggleActiveRequest request) {
        userService.updateActiveStatus(id, request.active());
        UserResponse updated = userService.getUserById(id);
        String statusText = request.active() ? "activated" : "deactivated";
        return ResponseEntity.ok(ApiResponse.success("Student account " + statusText + " successfully", updated));
    }
}
