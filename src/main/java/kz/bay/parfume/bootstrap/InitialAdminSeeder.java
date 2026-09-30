package kz.bay.parfume.bootstrap;

import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Order(1)
@Component
@RequiredArgsConstructor
public class InitialAdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.production-mode:false}")
    private boolean productionMode;

    @Value("${app.initial-admin.email:}")
    private String email;

    @Value("${app.initial-admin.password:}")
    private String password;

    @Value("${app.initial-admin.full-name:BAY Admin}")
    private String fullName;

    @Value("${app.initial-trader.email:}")
    private String traderEmail;

    @Value("${app.initial-trader.password:}")
    private String traderPassword;

    @Value("${app.initial-trader.full-name:BAY Trader}")
    private String traderFullName;

    @Value("${app.initial-trader.phone:}")
    private String traderPhone;

    @Override
    public void run(String... args) {
        seedInitialAdmin();
        if (productionMode && userRepository.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE) == 0) {
            throw new IllegalStateException("INITIAL_ADMIN_EMAIL и INITIAL_ADMIN_PASSWORD обязательны при отсутствии активного ADMIN");
        }
        seedInitialTrader();
    }

    private void seedInitialAdmin() {
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            log.info("Initial admin seeding skipped: app.initial-admin.email/password are empty");
            return;
        }
        seedUser(email, password, fullName, null, Role.ADMIN, "Initial admin");
    }

    private void seedInitialTrader() {
        if (!StringUtils.hasText(traderEmail) || !StringUtils.hasText(traderPassword)) {
            log.info("Initial trader seeding skipped: app.initial-trader.email/password are empty");
            return;
        }
        seedUser(traderEmail, traderPassword, traderFullName, traderPhone, Role.TRADER, "Initial trader");
    }

    private void seedUser(String userEmail, String userPassword, String userFullName, String userPhone, Role role, String logPrefix) {
        String normalizedEmail = userEmail.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.info("{} seeding skipped: user already exists: {}", logPrefix, normalizedEmail);
            return;
        }

        User user = new User();
        user.setFullName(userFullName);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(userPassword));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        if (StringUtils.hasText(userPhone)) {
            user.setPhone(userPhone.trim());
        }
        userRepository.save(user);
        log.info("{} created: {}", logPrefix, user.getEmail());
    }
}
