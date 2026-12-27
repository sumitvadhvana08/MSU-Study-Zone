package com.msustudyzone.service;

import com.msustudyzone.dto.GoogleLoginRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.exception.UnauthorizedException;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementation of GoogleAuthService.
 * Validates the ID token against Google's OAuth2 tokeninfo service,
 * persists the Google profile data in MySQL, and sets up the Spring Security session.
 */
@Service
public class GoogleAuthServiceImpl implements GoogleAuthService {

    private static final Logger log = LoggerFactory.getLogger(GoogleAuthServiceImpl.class);
    private static final String GOOGLE_TOKENINFO_URL = "https://oauth2.googleapis.com/tokeninfo?id_token=";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextRepository securityContextRepository;
    private final RestTemplate restTemplate;

    @Value("${app.google.client-id:}")
    private String configuredClientId;

    @Autowired
    public GoogleAuthServiceImpl(UserRepository userRepository,
                                 PasswordEncoder passwordEncoder,
                                 SecurityContextRepository securityContextRepository) {
        this(userRepository, passwordEncoder, securityContextRepository, new RestTemplate(), "");
    }

    GoogleAuthServiceImpl(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          SecurityContextRepository securityContextRepository,
                          RestTemplate restTemplate,
                          String configuredClientId) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityContextRepository = securityContextRepository;
        this.restTemplate = restTemplate;
        this.configuredClientId = configuredClientId;
    }

    @Override
    @Transactional
    public UserResponse authenticateGoogleUser(GoogleLoginRequest request,
                                               HttpServletRequest httpRequest,
                                               HttpServletResponse httpResponse) {
        Map<String, Object> tokenPayload = verifyGoogleToken(request.credential());

        String googleId = asNonBlankString(tokenPayload.get("sub"));
        String email = asNonBlankString(tokenPayload.get("email"));
        if (googleId == null || email == null) {
            throw new UnauthorizedException("Invalid Google token payload: missing sub or email claim");
        }
        email = email.toLowerCase();

        String name = (String) tokenPayload.get("name");
        String picture = (String) tokenPayload.get("picture");

        if (name == null || name.isBlank()) {
            name = email.split("@")[0];
        }

        log.info("Processing Google authentication for email: {}, googleId: {}", email, googleId);

        // 1. Look up user by Google ID
        Optional<User> userByGoogleId = userRepository.findByGoogleId(googleId);
        User user;

        if (userByGoogleId.isPresent()) {
            user = userByGoogleId.get();
            if (!user.isActive()) {
                throw new UnauthorizedException("Your account is deactivated. Please contact administrator.");
            }
            // Update picture if changed or newly provided
            if (picture != null && !picture.equals(user.getPictureUrl())) {
                userRepository.updateGoogleDetails(user.getId(), googleId, picture, user.getAuthProvider());
                user.setPictureUrl(picture);
            }
        } else {
            // 2. Look up user by email to link existing local account
            Optional<User> userByEmail = userRepository.findByEmail(email);
            if (userByEmail.isPresent()) {
                user = userByEmail.get();
                if (!user.isActive()) {
                    throw new UnauthorizedException("Your account is deactivated. Please contact administrator.");
                }
                userRepository.updateGoogleDetails(user.getId(), googleId, picture, "GOOGLE");
                user.setGoogleId(googleId);
                user.setPictureUrl(picture);
                user.setAuthProvider("GOOGLE");
                log.info("Linked existing local user {} with Google ID {}", email, googleId);
            } else {
                // 3. Register as a new user with Google profile data
                User newUser = new User();
                newUser.setFullName(name);
                newUser.setEmail(email);
                // Assign a randomized unguessable password hash so the account is secure
                newUser.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
                newUser.setRole(Role.STUDENT);
                newUser.setBranchId(request.branchId());
                newUser.setSemesterId(request.semesterId());
                newUser.setActive(true);
                newUser.setGoogleId(googleId);
                newUser.setPictureUrl(picture);
                newUser.setAuthProvider("GOOGLE");

                user = userRepository.save(newUser);
                log.info("Registered new Google student user with ID: {}, email: {}", user.getId(), user.getEmail());
            }
        }

        // Refresh user record from DB to get joined branch and semester names if any
        user = userRepository.findById(user.getId()).orElse(user);

        // Establish Spring Security Context & Session
        CustomUserDetails userDetails = new CustomUserDetails(user);
        Authentication authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        log.info("Successfully established authenticated session for Google user {} (Role: {})",
                user.getEmail(), user.getRole());

        return UserResponse.fromUser(user);
    }

    private Map<String, Object> verifyGoogleToken(String credential) {
        if (credential == null || credential.isBlank()) {
            throw new UnauthorizedException("Missing Google ID token credential");
        }

        if (configuredClientId == null || configuredClientId.isBlank()) {
            throw new UnauthorizedException("Google Sign-In is not configured on the server");
        }

        try {
            String verifyUrl = GOOGLE_TOKENINFO_URL + credential.trim();
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    verifyUrl,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<>() {}
            );

            Map<String, Object> body = response.getBody();
            if (body == null || asNonBlankString(body.get("sub")) == null || asNonBlankString(body.get("email")) == null) {
                throw new UnauthorizedException("Invalid Google token payload: missing sub or email claim");
            }

            // Strictly verify token audience matches our configured Google OAuth Client ID
            String aud = asNonBlankString(body.get("aud"));
            if (aud == null || !configuredClientId.trim().equals(aud)) {
                log.warn("Rejected Google token due to invalid or mismatched audience claim");
                throw new UnauthorizedException("Invalid Google token audience");
            }

            // Require verified email before any login, account linking, or registration
            if (!isEmailVerified(body.get("email_verified"))) {
                log.warn("Rejected Google token because email_verified is not true");
                throw new UnauthorizedException("Google account email is not verified");
            }

            return body;
        } catch (UnauthorizedException e) {
            throw e;
        } catch (RestClientResponseException e) {
            log.error("Google token verification failed with status {}", e.getStatusCode());
            throw new UnauthorizedException("Failed to verify Google identity credential");
        } catch (Exception e) {
            log.error("Error communicating with Google tokeninfo endpoint", e);
            throw new UnauthorizedException("Google authentication verification service error");
        }
    }

    private String asNonBlankString(Object value) {
        if (value instanceof String str) {
            String trimmed = str.trim();
            return trimmed.isEmpty() ? null : trimmed;
        }
        return null;
    }

    private boolean isEmailVerified(Object value) {
        if (value instanceof Boolean boolVal) {
            return boolVal;
        }
        if (value instanceof String strVal) {
            return "true".equalsIgnoreCase(strVal.trim());
        }
        return false;
    }
}
