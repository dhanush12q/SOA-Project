package com.wallet.soa.user.config;

import com.wallet.soa.user.model.KycStatus;
import com.wallet.soa.user.model.UserProfile;
import com.wallet.soa.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserProfileRepository userProfileRepository;

    @Override
    public void run(String... args) {
        if (userProfileRepository.count() == 0) {
            log.info("Initializing User Profiles in User Service...");

            UserProfile admin = UserProfile.builder()
                    .id(1L)
                    .email("admin@example.com")
                    .fullName("System Administrator")
                    .phoneNumber("+91-9876543210")
                    .address("Admin HQ, New Delhi")
                    .kycStatus(KycStatus.VERIFIED)
                    .active(true)
                    .role("ROLE_ADMIN")
                    .build();
            userProfileRepository.save(admin);

            UserProfile alice = UserProfile.builder()
                    .id(2L)
                    .email("alice@example.com")
                    .fullName("Alice Sharma")
                    .phoneNumber("+91-9811223344")
                    .address("42 Cyber City, Gurugram")
                    .kycStatus(KycStatus.VERIFIED)
                    .active(true)
                    .role("ROLE_USER")
                    .build();
            userProfileRepository.save(alice);

            UserProfile bob = UserProfile.builder()
                    .id(3L)
                    .email("bob@example.com")
                    .fullName("Bob Verma")
                    .phoneNumber("+91-9822334455")
                    .address("88 Tech Park, Bengaluru")
                    .kycStatus(KycStatus.VERIFIED)
                    .active(true)
                    .role("ROLE_USER")
                    .build();
            userProfileRepository.save(bob);

            UserProfile dhanush = UserProfile.builder()
                    .id(4L)
                    .email("dhanush@example.com")
                    .fullName("Dhanush")
                    .phoneNumber("+91-9876500000")
                    .address("India")
                    .kycStatus(KycStatus.VERIFIED)
                    .active(true)
                    .role("ROLE_USER")
                    .build();
            userProfileRepository.save(dhanush);

            log.info("User profiles seeded successfully.");
        }
    }
}
