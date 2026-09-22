package com.wallet.soa.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginRequest {

    @NotBlank(message = "Username or Email is required")
    private String identifier; // can be username or email

    @NotBlank(message = "Password is required")
    private String password;
}
