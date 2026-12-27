package com.msustudyzone.repository;

import com.msustudyzone.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for User data access operations.
 */
public interface UserRepository {

    Optional<User> findById(Long id);

    Optional<User> findByEmail(String email);

    Optional<User> findByGoogleId(String googleId);

    boolean existsByEmail(String email);

    User save(User user);

    void updateProfile(Long userId, String fullName, Long branchId, Long semesterId);

    void updateGoogleDetails(Long userId, String googleId, String pictureUrl, String authProvider);

    void updatePassword(Long userId, String passwordHash);

    void updateActiveStatus(Long userId, boolean active);

    List<User> findAllStudents(String search);

    List<User> findRecentStudents(int limit);

    long countStudents();
}
