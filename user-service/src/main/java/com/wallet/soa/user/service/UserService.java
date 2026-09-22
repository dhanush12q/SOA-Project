package com.wallet.soa.user.service;

import com.wallet.soa.user.dto.UserProfileRequest;
import com.wallet.soa.user.dto.UserProfileResponse;
import com.wallet.soa.user.model.KycStatus;
import com.wallet.soa.user.model.UserProfile;
import com.wallet.soa.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserProfileRepository userProfileRepository;

    public UserProfileResponse getUserById(Long id) {
        UserProfile user = userProfileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + id));
        return mapToResponse(user);
    }

    public UserProfileResponse getUserByEmail(String email) {
        UserProfile user = userProfileRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + email));
        return mapToResponse(user);
    }

    public List<UserProfileResponse> getAllUsers() {
        return userProfileRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserProfileResponse createOrUpdateProfile(UserProfileRequest request) {
        UserProfile user = userProfileRepository.findById(request.getId())
                .orElse(UserProfile.builder()
                        .id(request.getId())
                        .email(request.getEmail())
                        .role(request.getRole() != null ? request.getRole() : "ROLE_USER")
                        .build());

        user.setFullName(request.getFullName());
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getAddress() != null) {
            user.setAddress(request.getAddress());
        }
        if (request.getKycStatus() != null) {
            user.setKycStatus(request.getKycStatus());
        }
        if (request.getRole() != null) {
            user.setRole(request.getRole());
        }

        UserProfile saved = userProfileRepository.save(user);
        return mapToResponse(saved);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long id, UserProfileRequest request) {
        UserProfile user = userProfileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + id));

        if (request.getFullName() != null) {
            user.setFullName(request.getFullName());
        }
        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getAddress() != null) {
            user.setAddress(request.getAddress());
        }
        if (request.getKycStatus() != null) {
            user.setKycStatus(request.getKycStatus());
        }

        UserProfile saved = userProfileRepository.save(user);
        return mapToResponse(saved);
    }

    @Transactional
    public void deactivateUser(Long id) {
        UserProfile user = userProfileRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found with id: " + id));
        user.setActive(false);
        userProfileRepository.save(user);
    }

    public UserProfileResponse mapToResponse(UserProfile user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .address(user.getAddress())
                .kycStatus(user.getKycStatus())
                .active(user.isActive())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
