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
@org.springframework.context.annotation.Import(AdminInvariantLock.class)
class AdminInvariantLockTest {

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        kz.bay.parfume.support.PostgresTestDatabase.configure(registry);
    }

    @Autowired AdminInvariantLock lock;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager manager;

    @Test
    void lockIsHeldUntilRollbackAndThenReleased() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            new TransactionTemplate(manager).executeWithoutResult(status -> {
                lock.acquire();
                try {
                    Boolean acquired = executor.submit(() -> new TransactionTemplate(manager).execute(other ->
                            jdbc.queryForObject("select pg_try_advisory_xact_lock(4342105, 1)", Boolean.class)))
                            .get(5, TimeUnit.SECONDS);
                    assertThat(acquired).isFalse();
                } catch (Exception failure) {
                    throw new IllegalStateException(failure);
                }
                status.setRollbackOnly();
            });
            Boolean acquired = executor.submit(() -> new TransactionTemplate(manager).execute(status ->
                    jdbc.queryForObject("select pg_try_advisory_xact_lock(4342105, 1)", Boolean.class)))
                    .get(5, TimeUnit.SECONDS);
            assertThat(acquired).isTrue();
        }
    }

    @Test
    void refusesLockOutsideTransaction() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> lock.acquire())
                .isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
    }
}
