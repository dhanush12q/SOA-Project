package com.wallet.soa.auth;

import com.wallet.soa.auth.dto.AuthResponse;
import com.wallet.soa.auth.dto.LoginRequest;
import com.wallet.soa.auth.dto.RegisterRequest;
import com.wallet.soa.auth.model.Role;
import com.wallet.soa.auth.service.AuthService;
import com.wallet.soa.auth.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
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
}
