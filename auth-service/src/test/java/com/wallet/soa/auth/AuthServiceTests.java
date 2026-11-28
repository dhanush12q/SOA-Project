package com.wallet.soa.auth;

import com.wallet.soa.auth.dto.AuthResponse;
import com.wallet.soa.auth.dto.LoginRequest;
import com.wallet.soa.auth.dto.RegisterRequest;
import com.wallet.soa.auth.model.Role;
import com.wallet.soa.auth.service.AuthService;
import com.wallet.soa.auth.service.JwtService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Tag("unit")
@Tag("security")
@Tag("auth")
class AuthServiceTests {

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtService jwtService;

    @Test
    void testRegisterAndLogin() {
        RegisterRequest registerReq = RegisterRequest.builder()
                .username("testuser1")
                .email("testuser1@example.com")
                .password("Password@123")
                .fullName("Test User One")
                .role(Role.ROLE_USER)
                .build();

        AuthResponse regResponse = authService.register(registerReq);
        assertNotNull(regResponse);
        assertNotNull(regResponse.getAccessToken());
        assertEquals("testuser1@example.com", regResponse.getUser().getEmail());

        // Validate generated token
        assertTrue(jwtService.validateToken(regResponse.getAccessToken()));
        assertEquals("testuser1@example.com", jwtService.extractEmail(regResponse.getAccessToken()));

        // Test Login
        LoginRequest loginReq = LoginRequest.builder()
                .identifier("testuser1@example.com")
                .password("Password@123")
                .build();

        AuthResponse loginResponse = authService.login(loginReq);
        assertNotNull(loginResponse);
        assertNotNull(loginResponse.getAccessToken());
    }

    @Test
    void testLoginWithInvalidPasswordThrowsException() {
        LoginRequest loginReq = LoginRequest.builder()
                .identifier("admin@example.com")
                .password("WrongPassword")
                .build();

        assertThrows(IllegalArgumentException.class, () -> authService.login(loginReq));
    }

    @Test
    void testDuplicateEmailRegistrationThrowsException() {
        RegisterRequest registerReq = RegisterRequest.builder()
                .username("uniqueuser123")
                .email("alice@example.com") // Already registered email
                .password("Password@123")
                .fullName("Duplicate Email User")
                .role(Role.ROLE_USER)
                .build();

        assertThrows(IllegalArgumentException.class, () -> authService.register(registerReq));
    }

    @Test
    void testDuplicateUsernameRegistrationThrowsException() {
        RegisterRequest registerReq = RegisterRequest.builder()
                .username("alice") // Already registered username
                .email("newalice@example.com")
                .password("Password@123")
                .fullName("Duplicate Username User")
                .role(Role.ROLE_USER)
                .build();

        assertThrows(IllegalArgumentException.class, () -> authService.register(registerReq));
    }

    @Test
    void testLoginNonExistentUserThrowsException() {
        LoginRequest loginReq = LoginRequest.builder()
                .identifier("nonexistent@example.com")
                .password("Password@123")
                .build();

        assertThrows(IllegalArgumentException.class, () -> authService.login(loginReq));
    }

    @Test
    void testRefreshTokenLifecycle() {
        LoginRequest loginReq = LoginRequest.builder()
                .identifier("alice@example.com")
                .password("Alice@123")
                .build();

        AuthResponse loginResponse = authService.login(loginReq);
        assertNotNull(loginResponse.getRefreshToken());

        // Refresh token
        com.wallet.soa.auth.dto.RefreshTokenRequest refreshReq = com.wallet.soa.auth.dto.RefreshTokenRequest.builder()
                .refreshToken(loginResponse.getRefreshToken())
                .build();

        AuthResponse refreshed = authService.refreshToken(refreshReq);
        assertNotNull(refreshed);
        assertNotNull(refreshed.getAccessToken());
        assertTrue(jwtService.validateToken(refreshed.getAccessToken()));
        assertEquals("alice@example.com", jwtService.extractEmail(refreshed.getAccessToken()));
    }

    @Test
    void testTamperedAndInvalidJwtValidation() {
        assertFalse(jwtService.validateToken(null));
        assertFalse(jwtService.validateToken(""));
        assertFalse(jwtService.validateToken("not.a.valid.jwt.token"));

        LoginRequest loginReq = LoginRequest.builder()
                .identifier("alice@example.com")
                .password("Alice@123")
                .build();
        AuthResponse loginResponse = authService.login(loginReq);

        String validToken = loginResponse.getAccessToken();
        String tamperedToken = validToken.substring(0, validToken.length() - 6) + "XXXXXX";
        assertFalse(jwtService.validateToken(tamperedToken));
    }
}
