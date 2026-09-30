package kz.bay.parfume.support;

import kz.bay.parfume.bootstrap.TestDataSeeder;
import kz.bay.parfume.modules.cash.application.CashShiftService;
import kz.bay.parfume.modules.cash.dto.CloseShiftRequest;
import kz.bay.parfume.modules.expenses.application.ExpenseService;
import kz.bay.parfume.modules.expenses.dto.ExpenseRequest;
import kz.bay.parfume.modules.expenses.persistence.ExpenseRepository;
import kz.bay.parfume.modules.inventory.application.*;
import kz.bay.parfume.modules.inventory.dto.*;
import kz.bay.parfume.modules.reports.application.ReportService;
import kz.bay.parfume.shared.exception.ApiException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.support.TransactionTemplate;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

@Import({TestDataSeeder.class, CashShiftService.class, ExpenseService.class, ReportService.class,
        PerfumeService.class, BottleService.class, StockMovementService.class})
@TestPropertySource(properties="app.seed-test-data=false")
class DatabaseWorkflowTest extends PostgresIntegrationTest {
    @Autowired TestDataSeeder seeder;
    @Autowired CashShiftService cash;
    @Autowired ExpenseService expenses;
    @Autowired ExpenseRepository expenseRepository;
    @Autowired kz.bay.parfume.modules.sales.persistence.SaleRepository salesRepository;
    @Autowired ReportService reports;
    @Autowired PerfumeService perfumes;
    @Autowired BottleService bottles;
    @MockBean kz.bay.parfume.shared.notification.NotificationGateway notifications;
    @MockBean kz.bay.parfume.modules.audit.application.AuditLogService audit;
    @BeforeEach void resetFixtures() {
        jdbc.execute("TRUNCATE users, perfumes, bottles, audit_log CASCADE");
        org.springframework.test.util.ReflectionTestUtils.setField(seeder,"seedTestData",true);
    }

    @Test void seedFreshSchemaAndRerunPreserveSoldArchivedBottle() {
        user("ADMIN"); user("TRADER");
        seeder.run();
        assertThat(jdbc.queryForObject("select count(*) from sales where cash_amount=total_amount and non_cash_amount=0",Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from sale_items where item_type='PERFUME'",Integer.class)).isEqualTo(1);
        jdbc.update("update bottles set stock_quantity=3,status='ARCHIVED',sale_price=999 where sku='BTL-005'");
        seeder.run();
        assertThat(jdbc.queryForObject("select stock_quantity from bottles where sku='BTL-005'",Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select status from bottles where sku='BTL-005'",String.class)).isEqualTo("ARCHIVED");
        assertThat(jdbc.queryForObject("select sale_price from bottles where sku='BTL-005'",BigDecimal.class)).isEqualByComparingTo("999");
        assertThat(jdbc.queryForObject("select count(*) from sales",Integer.class)).isEqualTo(1);
    }

    @Test void firstSeedDoesNotOverwriteExistingBottleWithoutMarker() {
        user("ADMIN"); user("TRADER");
        jdbc.update("insert into bottles(name,sku,volume_ml,purchase_price,sale_price,stock_quantity,min_stock_quantity,status,created_at,updated_at) values ('Existing','BTL-005',5,5,999,3,1,'ARCHIVED',now(),now())");
        seeder.run();
        assertThat(jdbc.queryForObject("select stock_quantity from bottles where sku='BTL-005'",Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select status from bottles where sku='BTL-005'",String.class)).isEqualTo("ARCHIVED");
    }

    @Test void inventoryUsesDatabaseVersionAndAcceptsUnchangedOrZeroFact() {
        user("ADMIN"); user("TRADER"); seeder.run();
        var perfume = perfumes.findAll().getFirst();
        var updated = perfumes.adjustStock(perfume.id(),new StockAdjustmentRequest(1,"RECEIPT",null,null));
        assertThat(updated.version()).isGreaterThan(perfume.version());
        assertThatThrownBy(() -> perfumes.adjustStock(perfume.id(),new StockAdjustmentRequest(90,"INVENTORY",perfume.version(),null)))
                .isInstanceOf(ApiException.class);
        var fresh = perfumes.findById(perfume.id());
        int movements = jdbc.queryForObject("select count(*) from stock_movements",Integer.class);
        perfumes.adjustStock(fresh.id(),new StockAdjustmentRequest(fresh.stockQuantity(),"INVENTORY",fresh.version(),null));
        assertThat(jdbc.queryForObject("select count(*) from stock_movements",Integer.class)).isEqualTo(movements);
        fresh=perfumes.findById(fresh.id());
        perfumes.adjustStock(fresh.id(),new StockAdjustmentRequest(0,"INVENTORY",fresh.version(),null));
        assertThat(perfumes.findById(fresh.id()).stockQuantity()).isZero();
        var bottle = bottles.findAll().getFirst();
        bottles.adjustStock(bottle.id(),new BottleStockAdjustmentRequest(1,"WRITE_OFF",null));
        assertThatThrownBy(() -> bottles.adjustStock(bottle.id(),new BottleStockAdjustmentRequest(0,"INVENTORY",bottle.version())))
                .isInstanceOf(ApiException.class);
        var current = bottles.findAll().stream().filter(b -> b.id().equals(bottle.id())).findFirst().orElseThrow();
        bottles.adjustStock(current.id(),new BottleStockAdjustmentRequest(0,"INVENTORY",current.version()));
        assertThat(jdbc.queryForObject("select stock_quantity from bottles where id=?",Integer.class,current.id())).isZero();
    }

    @Test void closeWinsExpenseCannotCommitToClosedShift() throws Exception { expenseCloseRace(true); }
    @Test void expenseWinsCloseReportIncludesExpenseFromAnotherAdmin() throws Exception { expenseCloseRace(false); }

    private void expenseCloseRace(boolean closeFirst) throws Exception {
        Long owner=user("ADMIN"), other=user("ADMIN");
        Long shift=jdbc.queryForObject("insert into cash_shifts(opened_by_user_id,status,opening_cash,opened_at,business_date,daily_shift_number) values (?,'OPEN',1000,now(),CURRENT_DATE,1) returning id",Long.class,owner);
        var expense=new ExpenseRequest("Test","Test",BigDecimal.TEN,null,ExpenseRequest.FundingSource.CASH_SHIFT,shift);
        CountDownLatch held=new CountDownLatch(1), release=new CountDownLatch(1), started=new CountDownLatch(1);
        try (ExecutorService pool=Executors.newFixedThreadPool(2)) {
            Future<?> first=pool.submit(() -> {
                actor(other);
                try { new TransactionTemplate(manager).executeWithoutResult(tx -> {
                    if(closeFirst) cash.close(shift,new CloseShiftRequest(new BigDecimal("1000"),null));
                    else expenses.create(expense);
                    held.countDown();
                    try { if(!release.await(10,TimeUnit.SECONDS)) throw new IllegalStateException("timeout"); }
                    catch(InterruptedException e) { throw new IllegalStateException(e); }
                }); } finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
            });
            try {
                assertThat(held.await(10,TimeUnit.SECONDS)).isTrue();
                Future<?> second=pool.submit(() -> {
                    actor(owner); started.countDown();
                    try {
                        if(closeFirst) assertThatThrownBy(() -> expenses.create(expense)).isInstanceOf(ApiException.class);
                        else cash.close(shift,new CloseShiftRequest(new BigDecimal("990"),null));
                    } finally { org.springframework.security.core.context.SecurityContextHolder.clearContext(); }
                });
                assertThat(started.await(5,TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> second.get(200,TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
                release.countDown(); first.get(10,TimeUnit.SECONDS); second.get(10,TimeUnit.SECONDS);
            } finally { release.countDown(); }
        }
        var report=reports.getCashShiftReport(shift);
        assertThat(report.expenses()).isEqualByComparingTo(closeFirst?"0":"10");
        assertThat(report.expectedCash()).isEqualByComparingTo(closeFirst?"1000":"990");
    }

    @Test void adjacentPeriodsExcludeEndAndIncludeStartAtMicrosecondPrecision() {
        Long admin=user("ADMIN");
        OffsetDateTime end=OffsetDateTime.parse("2026-09-25T00:00:00Z");
        Long shift=jdbc.queryForObject("insert into cash_shifts(opened_by_user_id,status,opening_cash,opened_at,business_date,daily_shift_number) values (?,'OPEN',0,?,CURRENT_DATE,1) returning id",Long.class,admin,end.minusDays(1));
        for(var time:java.util.List.of(end.minusNanos(1000),end,end.plusNanos(1000))) {
            jdbc.update("insert into expenses(title,category,amount,created_by_user_id,created_at) values ('Test','Test',10,?,?)",admin,time);
            jdbc.update("insert into sales(shift_id,trader_id,payment_method,total_amount,gross_amount,discount_percent,discount_amount,cash_amount,non_cash_amount,created_at) values (?,?,'CASH',10,10,0,0,10,0,?)",shift,admin,time);
        }
        assertThat(expenseRepository.findAllByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(end.minusDays(1),end)).hasSize(1);
        assertThat(expenseRepository.findAllByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(end,end.plusDays(1))).hasSize(2);
        assertThat(salesRepository.findAllByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(end.minusDays(1),end)).hasSize(1);
        assertThat(salesRepository.findAllByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(end,end.plusDays(1))).hasSize(2);
    }
}
