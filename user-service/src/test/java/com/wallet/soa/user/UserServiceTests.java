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

    @Test
    void testNonExistentUserThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> userService.getUserById(999999L));
        assertThrows(IllegalArgumentException.class, () -> userService.getUserByEmail("doesnotexist@example.com"));
    }

    @Test
    void testUpdateUserProfile() {
        UserProfileRequest request = UserProfileRequest.builder()
                .id(101L)
                .email("update.tester@example.com")
                .fullName("Original Name")
                .phoneNumber("+91-1111122222")
                .build();
        userService.createOrUpdateProfile(request);

        UserProfileRequest updateReq = UserProfileRequest.builder()
                .fullName("Updated Name")
                .phoneNumber("+91-3333344444")
                .address("456 New Road")
                .build();
        UserProfileResponse updated = userService.updateProfile(101L, updateReq);
        assertEquals("Updated Name", updated.getFullName());
        assertEquals("+91-3333344444", updated.getPhoneNumber());
    }

    @Test
    void testDeactivateUser() {
        UserProfileRequest request = UserProfileRequest.builder()
                .id(102L)
                .email("deact.tester@example.com")
                .fullName("Deact User")
                .build();
        userService.createOrUpdateProfile(request);

        userService.deactivateUser(102L);
        UserProfileResponse deactivated = userService.getUserById(102L);
        assertFalse(deactivated.isActive());
    }
}
