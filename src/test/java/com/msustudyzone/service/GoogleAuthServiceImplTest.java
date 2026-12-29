package com.msustudyzone.service;

import com.msustudyzone.dto.GoogleLoginRequest;
import com.msustudyzone.dto.UserResponse;
import com.msustudyzone.exception.UnauthorizedException;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Offline unit tests for GoogleAuthServiceImpl audience and email_verified checks.
 */
class GoogleAuthServiceImplTest {

    private static final String CLIENT_ID = "expected-client-id.apps.googleusercontent.com";

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private SecurityContextRepository securityContextRepository;
    private RestTemplate restTemplate;
    private MockRestServiceServer mockServer;
    private GoogleAuthServiceImpl service;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        securityContextRepository = mock(SecurityContextRepository.class);
        restTemplate = new RestTemplate();
        mockServer = MockRestServiceServer.createServer(restTemplate);
        service = new GoogleAuthServiceImpl(
                userRepository, passwordEncoder, securityContextRepository, restTemplate, CLIENT_ID
        );
    }

    @Test
    @DisplayName("Should reject Google login when server client ID is not configured")
    void shouldRejectWhenClientIdBlank() {
        GoogleAuthServiceImpl unconfigured = new GoogleAuthServiceImpl(
                userRepository, passwordEncoder, securityContextRepository, restTemplate, ""
        );

        assertThrows(UnauthorizedException.class, () -> unconfigured.authenticateGoogleUser(
                new GoogleLoginRequest("fake-token", null, null),
                new MockHttpServletRequest(),
                new MockHttpServletResponse()
        ));
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject Google token when audience does not match configured client ID")
    void shouldRejectMismatchedAudience() {
        String body = """
                {
                  "sub": "12345",
                  "email": "student@example.com",
                  "email_verified": "true",
                  "aud": "other-app.apps.googleusercontent.com"
                }
                """;
        mockServer.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=tok-bad-aud"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        assertThrows(UnauthorizedException.class, () -> service.authenticateGoogleUser(
                new GoogleLoginRequest("tok-bad-aud", null, null),
                new MockHttpServletRequest(),
                new MockHttpServletResponse()
        ));
        mockServer.verify();
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject Google token when email_verified is false")
    void shouldRejectUnverifiedEmailFalse() {
        String body = """
                {
                  "sub": "12345",
                  "email": "student@example.com",
                  "email_verified": "false",
                  "aud": "expected-client-id.apps.googleusercontent.com"
                }
                """;
        mockServer.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=tok-unverified"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        assertThrows(UnauthorizedException.class, () -> service.authenticateGoogleUser(
                new GoogleLoginRequest("tok-unverified", null, null),
                new MockHttpServletRequest(),
                new MockHttpServletResponse()
        ));
        mockServer.verify();
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should reject Google token when email_verified claim is missing")
    void shouldRejectMissingEmailVerified() {
        String body = """
                {
                  "sub": "12345",
                  "email": "student@example.com",
                  "aud": "expected-client-id.apps.googleusercontent.com"
                }
                """;
        mockServer.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=tok-no-flag"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        assertThrows(UnauthorizedException.class, () -> service.authenticateGoogleUser(
                new GoogleLoginRequest("tok-no-flag", null, null),
                new MockHttpServletRequest(),
                new MockHttpServletResponse()
        ));
        mockServer.verify();
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Should authenticate valid Google token with matching aud and verified email")
    void shouldAcceptValidToken() {
        String body = """
                {
                  "sub": "google-sub-1",
                  "email": "Student@Example.com",
                  "name": "Test Student",
                  "email_verified": "true",
                  "aud": "expected-client-id.apps.googleusercontent.com"
                }
                """;
        mockServer.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=tok-ok"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        User existing = new User();
        existing.setId(7L);
        existing.setFullName("Test Student");
        existing.setEmail("student@example.com");
        existing.setPasswordHash("hashed");
        existing.setRole(Role.STUDENT);
        existing.setActive(true);
        existing.setGoogleId("google-sub-1");
        existing.setAuthProvider("GOOGLE");

        when(userRepository.findByGoogleId("google-sub-1")).thenReturn(Optional.of(existing));
        when(userRepository.findById(7L)).thenReturn(Optional.of(existing));

        UserResponse response = service.authenticateGoogleUser(
                new GoogleLoginRequest("tok-ok", null, null),
                new MockHttpServletRequest(),
                new MockHttpServletResponse()
        );

        assertEquals(7L, response.id());
        assertEquals("student@example.com", response.email());
        verify(securityContextRepository).saveContext(any(), any(), any());
        mockServer.verify();
    }

    @Test
    @DisplayName("Should preserve LOCAL authProvider when linking an existing local account")
    void shouldPreserveLocalAuthProviderOnLink() {
        String body = """
                {
                  "sub": "google-sub-local",
                  "email": "local@example.com",
                  "name": "Local Student",
                  "picture": "https://example.com/pic.png",
                  "email_verified": true,
                  "aud": "expected-client-id.apps.googleusercontent.com"
                }
                """;
        mockServer.expect(requestTo("https://oauth2.googleapis.com/tokeninfo?id_token=tok-link"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));

        User local = new User();
        local.setId(9L);
        local.setFullName("Local Student");
        local.setEmail("local@example.com");
        local.setPasswordHash("hashed");
        local.setRole(Role.STUDENT);
        local.setActive(true);
        local.setAuthProvider("LOCAL");

        when(userRepository.findByGoogleId("google-sub-local")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("local@example.com")).thenReturn(Optional.of(local));
        when(userRepository.findById(9L)).thenReturn(Optional.of(local));

        UserResponse response = service.authenticateGoogleUser(
                new GoogleLoginRequest("tok-link", null, null),
                new MockHttpServletRequest(),
                new MockHttpServletResponse()
        );

        assertEquals("LOCAL", response.authProvider());
        verify(userRepository).updateGoogleDetails(9L, "google-sub-local", "https://example.com/pic.png", "LOCAL");
        mockServer.verify();
    }
}
