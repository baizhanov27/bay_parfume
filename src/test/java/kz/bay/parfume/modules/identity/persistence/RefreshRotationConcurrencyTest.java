package kz.bay.parfume.modules.identity.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@org.junit.jupiter.api.condition.EnabledIf("kz.bay.parfume.support.PostgresTestDatabase#available")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@org.springframework.context.annotation.Import(kz.bay.parfume.modules.identity.application.AuthService.class)
class RefreshRotationConcurrencyTest {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        kz.bay.parfume.support.PostgresTestDatabase.configure(registry);
    }

    @Autowired kz.bay.parfume.modules.identity.application.AuthService auth;
    @Autowired JdbcTemplate jdbc;
    @org.springframework.boot.test.mock.mockito.MockBean kz.bay.parfume.platform.security.JwtService jwt;
    @org.springframework.boot.test.mock.mockito.MockBean org.springframework.security.crypto.password.PasswordEncoder encoder;
    @org.springframework.boot.test.mock.mockito.MockBean kz.bay.parfume.shared.notification.NotificationGateway notifications;
    @org.springframework.boot.test.mock.mockito.MockBean kz.bay.parfume.modules.audit.application.AuditLogService audit;

    @Test
    void concurrentRotationHasOneSuccessAndReplayRevocationCommits() throws Exception {
        String raw = UUID.randomUUID().toString();
        UUID family = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now();
        Long user = jdbc.queryForObject("insert into users (full_name, email, password_hash, role, status, created_at, updated_at) "
                + "values (?, ?, 'hash', 'TRADER', 'ACTIVE', ?, ?) returning id", Long.class, "Refresh test", raw + "@test.local", now, now);
        jdbc.update("insert into refresh_tokens (user_id, token_hash, family_id, expires_at, created_at) values (?, ?, ?, ?, ?)",
                user, auth.hashToken(raw), family, now.plusHours(1), now);
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(20)) {
            var results = new ArrayList<Future<Integer>>();
            for (int i = 0; i < 20; i++) {
                results.add(executor.submit(() -> {
                    if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Start timed out");
                    try {
                        auth.refresh(new kz.bay.parfume.modules.identity.dto.RefreshTokenRequest(raw));
                        return 1;
                    } catch (kz.bay.parfume.shared.exception.ApiException rejected) {
                        assertThat(rejected.getStatus()).isEqualTo(org.springframework.http.HttpStatus.UNAUTHORIZED);
                        return 0;
                    }
                }));
            }
            start.countDown();
            int successes = 0;
            for (var result : results) successes += result.get(30, TimeUnit.SECONDS);
            assertThat(successes).isEqualTo(1);
        }
        assertThat(jdbc.queryForObject("select count(*) from refresh_tokens where family_id = ?", Integer.class, family)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from refresh_tokens where family_id = ? and revoked_at is null", Integer.class, family)).isZero();
    }
}
