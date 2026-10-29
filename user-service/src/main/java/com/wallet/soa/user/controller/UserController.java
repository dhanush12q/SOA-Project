package com.wallet.soa.user.controller;

import com.wallet.soa.user.dto.UserProfileRequest;
import com.wallet.soa.user.dto.UserProfileResponse;
import com.wallet.soa.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "User profile and identity operations")
public class UserController {

    private final UserService userService;

    /** GET /api/users/profile — current user profile (called by frontend after login) */
    @GetMapping("/profile")
    @Operation(summary = "Get current user profile", description = "Returns profile for the currently authenticated user via X-User-Id header")
    public ResponseEntity<UserProfileResponse> getMyProfile(
            @RequestHeader(value = "X-User-Id", required = false) Long userId
    ) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.getUserById(userId));
    }

    /** PUT /api/users/profile — update current user profile */
    @PutMapping("/profile")
    @Operation(summary = "Update current user profile", description = "Updates profile for the currently authenticated user")
    public ResponseEntity<UserProfileResponse> updateMyProfile(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestBody UserProfileRequest request
    ) {
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(userService.updateProfile(userId, request));
    }

    /** GET /api/users/all — admin: list all users */
    @GetMapping("/all")
    @Operation(summary = "Get all users (admin)", description = "Admin endpoint to list all user profiles")
    public ResponseEntity<List<UserProfileResponse>> getAllUsers(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role == null || !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user profile by ID", description = "Retrieves user details and KYC status")
    public ResponseEntity<UserProfileResponse> getUserById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if ((role == null || !role.contains("ADMIN")) && !id.equals(authenticatedUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping("/by-email/{email}")
    @Operation(summary = "Get user profile by email", description = "Retrieves user details by email address")
    public ResponseEntity<UserProfileResponse> getUserByEmail(
            @PathVariable String email,
            @RequestHeader(value = "X-User-Email", required = false) String authenticatedEmail,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedEmail == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if ((role == null || !role.contains("ADMIN")) && !email.equalsIgnoreCase(authenticatedEmail)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(userService.getUserByEmail(email));
    }

    @GetMapping
    @Operation(summary = "Get all users", description = "Admin endpoint to list all user profiles")
    public ResponseEntity<List<UserProfileResponse>> getAllUsersLegacy(
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role == null || !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PostMapping
    @Operation(summary = "Create or synchronize user profile", description = "Creates a profile entry for a registered user")
    public ResponseEntity<UserProfileResponse> createProfile(@Valid @RequestBody UserProfileRequest request) {
        UserProfileResponse response = userService.createOrUpdateProfile(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update user profile by ID", description = "Updates user contact details and information")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @PathVariable Long id,
            @RequestBody UserProfileRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long authenticatedUserId,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (authenticatedUserId == null && (role == null || !role.contains("ADMIN"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if ((role == null || !role.contains("ADMIN")) && !id.equals(authenticatedUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(userService.updateProfile(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate user", description = "Deactivates a user profile")
    public ResponseEntity<Void> deactivateUser(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String role
    ) {
        if (role == null || !role.contains("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        userService.deactivateUser(id);
        return ResponseEntity.noContent().build();
    }
}
