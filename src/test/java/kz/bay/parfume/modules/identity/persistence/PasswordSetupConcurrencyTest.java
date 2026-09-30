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
class PasswordSetupConcurrencyTest {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        kz.bay.parfume.support.PostgresTestDatabase.configure(registry);
    }

    @Autowired PasswordSetupTokenRepository tokens;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager manager;

    @Test
    void twentyConcurrentConsumersHaveExactlyOneWinner() throws Exception {
        String hash = createToken();
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(20)) {
            var results = new ArrayList<Future<Integer>>();
            for (int i = 0; i < 20; i++) {
                results.add(executor.submit(() -> {
                    if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Start timed out");
                    return new TransactionTemplate(manager).execute(status -> tokens.consume(hash, OffsetDateTime.now()));
                }));
            }
            start.countDown();
            int winners = 0;
            for (var result : results) winners += result.get(20, TimeUnit.SECONDS);
            assertThat(winners).isEqualTo(1);
        }
        assertThat(jdbc.queryForObject("select count(*) from password_setup_tokens where token_hash = ? and used_at is not null",
                Integer.class, hash)).isEqualTo(1);
    }

    @Test
    void rolledBackConsumptionLeavesTokenUsable() {
        String hash = createToken();
        new TransactionTemplate(manager).executeWithoutResult(status -> {
            assertThat(tokens.consume(hash, OffsetDateTime.now())).isEqualTo(1);
            status.setRollbackOnly();
        });
        Integer consumed = new TransactionTemplate(manager).execute(status -> tokens.consume(hash, OffsetDateTime.now()));
        assertThat(consumed).isEqualTo(1);
    }

    private String createToken() {
        String hash = UUID.randomUUID().toString();
        OffsetDateTime now = OffsetDateTime.now();
        Long user = jdbc.queryForObject("insert into users (full_name, email, role, status, created_at, updated_at) "
                + "values (?, ?, 'TRADER', 'PENDING_PASSWORD', ?, ?) returning id", Long.class, "Setup test", hash + "@test.local", now, now);
        jdbc.update("insert into password_setup_tokens (user_id, token_hash, expires_at, created_at) values (?, ?, ?, ?)",
                user, hash, now.plusHours(1), now);
        return hash;
    }
}
