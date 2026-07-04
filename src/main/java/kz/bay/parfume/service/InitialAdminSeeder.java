package kz.bay.parfume.service;

import kz.bay.parfume.entity.auth.User;
import kz.bay.parfume.enums.Role;
import kz.bay.parfume.enums.UserStatus;
import kz.bay.parfume.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class InitialAdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.initial-admin.email:}")
    private String email;

    @Value("${app.initial-admin.password:}")
    private String password;

    @Value("${app.initial-admin.full-name:BAY Admin}")
    private String fullName;

    @Override
    public void run(String... args) {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            log.info("Initial admin seeding skipped: app.initial-admin.email/password are empty");
            return;
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        User admin = new User();
        admin.setFullName(fullName);
        admin.setEmail(email.trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        userRepository.save(admin);
        log.info("Initial admin created: {}", admin.getEmail());
    }
}
