package com.wallet.soa.user.dto;

import com.wallet.soa.user.model.KycStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileRequest {

    private Long id;

    @Email
    @NotBlank
    private String email;

    @NotBlank
    private String fullName;

    private String phoneNumber;

    private String address;

    private KycStatus kycStatus;

    private String role;
}
