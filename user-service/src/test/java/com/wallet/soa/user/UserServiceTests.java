package com.wallet.soa.user;

import com.wallet.soa.user.dto.UserProfileRequest;
import com.wallet.soa.user.dto.UserProfileResponse;
import com.wallet.soa.user.model.KycStatus;
import com.wallet.soa.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class UserServiceTests {

    @Autowired
    private UserService userService;

    @Test
    void testGetAndCreateUserProfile() {
        UserProfileRequest request = UserProfileRequest.builder()
                .id(100L)
                .email("test.profile@example.com")
                .fullName("Profile Tester")
                .phoneNumber("+91-9999988888")
                .address("100 Innovation Way")
                .kycStatus(KycStatus.VERIFIED)
                .build();

        UserProfileResponse created = userService.createOrUpdateProfile(request);
        assertNotNull(created);
        assertEquals("test.profile@example.com", created.getEmail());

        UserProfileResponse fetched = userService.getUserById(100L);
        assertEquals("Profile Tester", fetched.getFullName());
    }
}
