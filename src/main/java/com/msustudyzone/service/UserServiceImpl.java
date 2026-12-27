package com.msustudyzone.service;

import com.msustudyzone.dto.ChangePasswordRequest;
import com.msustudyzone.dto.RegisterRequest;
import com.msustudyzone.dto.UpdateProfileRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business service handling user accounts, profile updates, and credentials.
 */
@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public UserResponse registerStudent(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("An account with email " + request.email() + " already exists");
        }

        User user = new User();
        user.setFullName(request.fullName());
        user.setEmail(request.email().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT);
        user.setBranchId(request.branchId());
        user.setSemesterId(request.semesterId());
        user.setActive(true);

        User savedUser = userRepository.save(user);
        log.info("Registered new student with id: {} and email: {}", savedUser.getId(), savedUser.getEmail());
        return UserResponse.fromUser(savedUser);
    }

    @Override
    public UserResponse getCurrentUserProfile() {
        Long userId = SecurityUtils.getCurrentUserId();
        return getUserById(userId);
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        SecurityUtils.validateOwnershipOrAdmin(userId);

        User existing = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        userRepository.updateProfile(userId, request.fullName(), request.branchId(), request.semesterId());
        log.info("Updated profile for user id: {}", userId);

        return getUserById(userId);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SecurityUtils.validateOwnershipOrAdmin(userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("The current password provided is incorrect");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password");
        }

        String encodedNewPassword = passwordEncoder.encode(request.newPassword());
        userRepository.updatePassword(userId, encodedNewPassword);
        log.info("Successfully updated password for user id: {}", userId);
    }

    @Override
    public UserResponse getUserById(Long id) {
        return userRepository.findById(id)
                .map(UserResponse::fromUser)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    @Override
    public List<UserResponse> listStudents(String search) {
        return userRepository.findAllStudents(search)
                .stream()
                .map(UserResponse::fromUser)
                .toList();
    }

    @Override
    @Transactional
    public void updateActiveStatus(Long studentId, boolean active) {
        User user = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));

        if (user.getRole() != Role.STUDENT) {
            throw new BadRequestException("Cannot toggle active status for non-student accounts");
        }

        userRepository.updateActiveStatus(studentId, active);
        log.info("Updated student id: {} active status to {}", studentId, active);
    }
}
