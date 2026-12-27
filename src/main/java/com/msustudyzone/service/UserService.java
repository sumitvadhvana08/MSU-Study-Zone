package com.msustudyzone.service;

import com.msustudyzone.dto.ChangePasswordRequest;
import com.msustudyzone.dto.RegisterRequest;
import com.msustudyzone.dto.UpdateProfileRequest;
import com.msustudyzone.dto.UserResponse;

import java.util.List;

/**
 * Service managing user profiles, student registrations, and credentials.
 */
public interface UserService {

    UserResponse registerStudent(RegisterRequest request);

    UserResponse getCurrentUserProfile();

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);

    UserResponse getUserById(Long id);

    List<UserResponse> listStudents(String search);

    void updateActiveStatus(Long studentId, boolean active);
}
