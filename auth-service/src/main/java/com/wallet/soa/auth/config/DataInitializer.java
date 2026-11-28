package com.wallet.soa.auth.config;

import com.wallet.soa.auth.model.Role;
import com.wallet.soa.auth.model.User;
import com.wallet.soa.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            log.info("Seeding initial users and credentials for academic demonstration...");

            // Admin User
            User admin = User.builder()
                    .username("admin")
                    .email("admin@example.com")
                    .password(passwordEncoder.encode("Admin@123"))
                    .fullName("System Administrator")
                    .role(Role.ROLE_ADMIN)
                    .enabled(true)
                    .build();
            userRepository.save(admin);

            // User A (Alice)
            User userA = User.builder()
                    .username("alice")
                    .email("alice@example.com")
                    .password(passwordEncoder.encode("Alice@123"))
                    .fullName("Alice Sharma")
                    .role(Role.ROLE_USER)
                    .enabled(true)
                    .build();
            userRepository.save(userA);

            // User B (Bob)
            User userB = User.builder()
                    .username("bob")
                    .email("bob@example.com")
                    .password(passwordEncoder.encode("Bob@123"))
                    .fullName("Bob Verma")
                    .role(Role.ROLE_USER)
                    .enabled(true)
                    .build();
            userRepository.save(userB);

            // User C (Dhanush)
            User userDhanush = User.builder()
                    .username("dhanush")
                    .email("dhanush@example.com")
                    .password(passwordEncoder.encode("Password@123"))
                    .fullName("Dhanush")
                    .role(Role.ROLE_USER)
                    .enabled(true)
                    .build();
            userRepository.save(userDhanush);

            log.info("Initialized default users: admin@example.com, alice@example.com, bob@example.com, dhanush@example.com");
        }
    }
}
