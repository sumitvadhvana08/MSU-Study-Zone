package com.msustudyzone.service;

import com.msustudyzone.dto.LoginRequest;
import com.msustudyzone.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Service orchestrating authentication session lifecycle.
 */
public interface AuthService {

    UserResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse);

    void logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse);
}
