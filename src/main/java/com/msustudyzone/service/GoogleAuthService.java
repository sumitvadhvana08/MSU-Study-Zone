package com.msustudyzone.service;

import com.msustudyzone.dto.GoogleLoginRequest;
import com.msustudyzone.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Service for verifying Google OAuth2 ID tokens, syncing user profiles in the database,
 * and establishing authenticated sessions.
 */
public interface GoogleAuthService {

    UserResponse authenticateGoogleUser(GoogleLoginRequest request,
                                         HttpServletRequest httpRequest,
                                         HttpServletResponse httpResponse);
}
