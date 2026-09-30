package kz.bay.parfume.modules.cash.persistence;

import kz.bay.parfume.modules.cash.domain.CashShift;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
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

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@org.junit.jupiter.api.condition.EnabledIf("kz.bay.parfume.support.PostgresTestDatabase#available")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class CashShiftRepositoryConcurrencyTest {


    @DynamicPropertySource
    static void configurePostgres(DynamicPropertyRegistry registry) {
        kz.bay.parfume.support.PostgresTestDatabase.configure(registry);
    }

    @Autowired
    private CashShiftRepository cashShiftRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void findByIdForUpdate_serializesCloseAndSaleStatusCheck() throws Exception {
        Long shiftId = createOpenShift();
        CountDownLatch closeHasLock = new CountDownLatch(1);
        CountDownLatch allowCloseToCommit = new CountDownLatch(1);
        CountDownLatch saleStartedLockingRead = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Void> closeFuture = executor.submit(() -> {
                new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                    CashShift lockedShift = cashShiftRepository.findByIdForUpdate(shiftId).orElseThrow();
                    closeHasLock.countDown();
                    await(allowCloseToCommit);

                    lockedShift.setStatus(CashShiftStatus.CLOSED);
                    lockedShift.setClosedByUserId(lockedShift.getOpenedByUserId());
                    lockedShift.setClosingCash(BigDecimal.ZERO.setScale(2));
                    lockedShift.setClosedAt(OffsetDateTime.now());
                });
                return null;
            });

            assertThat(closeHasLock.await(5, TimeUnit.SECONDS)).isTrue();

            Future<CashShiftStatus> saleStatusFuture = executor.submit(() ->
                    new TransactionTemplate(transactionManager).execute(status -> {
                        saleStartedLockingRead.countDown();
                        return cashShiftRepository.findByIdForUpdate(shiftId)
                                .orElseThrow()
                                .getStatus();
                    })
            );

            assertThat(saleStartedLockingRead.await(5, TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() -> saleStatusFuture.get(300, TimeUnit.MILLISECONDS))
                    .isInstanceOf(TimeoutException.class);

            allowCloseToCommit.countDown();

            closeFuture.get(5, TimeUnit.SECONDS);
            assertThat(saleStatusFuture.get(5, TimeUnit.SECONDS)).isEqualTo(CashShiftStatus.CLOSED);
        } finally {
            allowCloseToCommit.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }
    }

    private Long createOpenShift() {
        return new TransactionTemplate(transactionManager).execute(status -> {
            OffsetDateTime now = OffsetDateTime.now();
            Long userId = jdbcTemplate.queryForObject(
                    """
                    insert into users (full_name, email, role, status, created_at, updated_at)
                    values (?, ?, ?, ?, ?, ?)
                    returning id
                    """,
                    Long.class,
                    "Lock Test Trader",
                    "cash-shift-lock-test@bay.local",
                    "TRADER",
                    "ACTIVE",
                    now,
                    now
            );

            return jdbcTemplate.queryForObject(
                    """
                    insert into cash_shifts (
                        opened_by_user_id, daily_shift_number, status, opening_cash, opened_at, business_date
                    )
                    values (?, ?, ?, ?, ?, CURRENT_DATE)
                    returning id
                    """,
                    Long.class,
                    userId,
                    1,
                    "OPEN",
                    BigDecimal.ZERO.setScale(2),
                    now
            );
        });
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out while coordinating concurrent transactions");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Concurrent transaction was interrupted", exception);
        }
    }
}
