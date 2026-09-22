package com.wallet.soa.user.dto;

import com.wallet.soa.user.model.KycStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileResponse {
    private Long id;
    private String email;
    private String fullName;
    private String phoneNumber;
    private String address;
    private KycStatus kycStatus;
    private boolean active;
    private String role;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
