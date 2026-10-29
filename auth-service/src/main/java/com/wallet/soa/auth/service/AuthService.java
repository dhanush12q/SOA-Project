package com.wallet.soa.auth.service;

import com.wallet.soa.auth.dto.*;
import com.wallet.soa.auth.model.RefreshToken;
import com.wallet.soa.auth.model.Role;
import com.wallet.soa.auth.model.User;
import com.wallet.soa.auth.repository.RefreshTokenRepository;
import com.wallet.soa.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RestTemplate restTemplate;

    @Value("${jwt.refreshExpirationMs:604800000}")
    private long refreshExpirationMs;

    /** URL of the user-service; defaults to direct port, overridable via config or discovered dynamically */
    @Value("${user-service.url:http://localhost:8082}")
    private String userServiceUrl;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private org.springframework.cloud.client.discovery.DiscoveryClient discoveryClient;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already registered: " + request.getEmail());
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username is already taken: " + request.getUsername());
        }

        Role role = request.getRole() != null ? request.getRole() : Role.ROLE_USER;

        User user = User.builder()
                .username(request.getUsername().trim())
                .email(request.getEmail().trim().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .role(role)
                .enabled(true)
                .build();

        User savedUser = userRepository.save(user);

        // Sync new user profile to user-service so admin "All Users" list is always current
        syncUserToUserService(savedUser);

        String accessToken = jwtService.generateToken(savedUser);
        RefreshToken refreshToken = createRefreshToken(savedUser);

        return AuthResponse.builder()
                .tokenType("Bearer")
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .expiresIn(jwtService.getExpirationMs() / 1000)
                .user(mapToUserDto(savedUser))
                .build();
    }

    private String resolveUserServiceBaseUrl() {
        if (discoveryClient != null) {
            try {
                var instances = discoveryClient.getInstances("user-service");
                if (instances != null && !instances.isEmpty()) {
                    return instances.get(0).getUri().toString();
                }
            } catch (Exception e) {
                log.debug("Discovery lookup failed, falling back to configured URL: {}", e.getMessage());
            }
        }
        return userServiceUrl;
    }

    /**
     * Pushes the newly registered user's profile to the user-service so that
     * GET /api/users/all (used by Admin Dashboard) returns up-to-date data.
     * This is fire-and-forget: a failure here must NOT roll back the registration.
     */
    private void syncUserToUserService(User savedUser) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("id", savedUser.getId());
            payload.put("email", savedUser.getEmail());
            payload.put("fullName", savedUser.getFullName());
            payload.put("role", savedUser.getRole().name());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);

            String targetBaseUrl = resolveUserServiceBaseUrl();
            restTemplate.postForObject(targetBaseUrl + "/api/users", entity, Object.class);
            log.info("Synced new user id={} to user-service via {}", savedUser.getId(), targetBaseUrl);
        } catch (Exception ex) {
            log.warn("Could not sync user id={} to user-service (non-fatal): {}", savedUser.getId(), ex.getMessage());
        }
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String identifier = request.getIdentifier().trim();
        User user = userRepository.findByEmail(identifier.toLowerCase())
                .or(() -> userRepository.findByUsername(identifier))
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Invalid credentials");
        }

        if (!user.isEnabled()) {
            throw new IllegalStateException("User account is disabled");
        }

        String accessToken = jwtService.generateToken(user);
        RefreshToken refreshToken = createRefreshToken(user);

        return AuthResponse.builder()
                .tokenType("Bearer")
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .expiresIn(jwtService.getExpirationMs() / 1000)
                .user(mapToUserDto(user))
                .build();
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if (refreshToken.getExpiryDate().isBefore(Instant.now())) {
            refreshTokenRepository.delete(refreshToken);
            throw new IllegalArgumentException("Refresh token was expired. Please make a new signin request");
        }

        User user = refreshToken.getUser();
        String newAccessToken = jwtService.generateToken(user);

        return AuthResponse.builder()
                .tokenType("Bearer")
                .accessToken(newAccessToken)
                .refreshToken(refreshToken.getToken())
                .expiresIn(jwtService.getExpirationMs() / 1000)
                .user(mapToUserDto(user))
                .build();
    }

    public UserDto getUserProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + userId));
        return mapToUserDto(user);
    }

    public UserDto getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + email));
        return mapToUserDto(user);
    }

    private RefreshToken createRefreshToken(User user) {
        RefreshToken refreshToken = refreshTokenRepository.findByUser(user)
                .orElse(RefreshToken.builder().user(user).build());

        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshExpirationMs));
        return refreshTokenRepository.save(refreshToken);
    }

    public UserDto mapToUserDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole())
                .enabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
