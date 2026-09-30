package kz.bay.parfume.bootstrap;

import kz.bay.parfume.modules.audit.domain.AuditLog;
import kz.bay.parfume.modules.inventory.domain.Bottle;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.modules.cash.domain.CashShift;
import kz.bay.parfume.modules.expenses.domain.Expense;
import kz.bay.parfume.modules.inventory.domain.Perfume;
import kz.bay.parfume.modules.inventory.domain.StockMovement;
import kz.bay.parfume.modules.sales.domain.Sale;
import kz.bay.parfume.modules.sales.domain.SaleItem;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
import kz.bay.parfume.modules.sales.domain.PaymentMethod;
import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.sales.domain.SaleItemType;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.modules.audit.persistence.AuditLogRepository;
import kz.bay.parfume.modules.inventory.persistence.BottleRepository;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.expenses.persistence.ExpenseRepository;
import kz.bay.parfume.modules.inventory.persistence.PerfumeRepository;
import kz.bay.parfume.modules.sales.persistence.SaleItemRepository;
import kz.bay.parfume.modules.sales.persistence.SaleRepository;
import kz.bay.parfume.modules.inventory.persistence.StockMovementRepository;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Optional;

@Slf4j
@Order(2)
@Component
@RequiredArgsConstructor
public class TestDataSeeder implements CommandLineRunner {

    private static final String MARKER_ACTION = "TEST_DATA_SEEDED_ML_UI_V2";
    private static final String MARKER_ENTITY_TYPE = "SYSTEM";
    @org.springframework.beans.factory.annotation.Value("${app.business-time-zone:Asia/Bishkek}")
    private String businessTimeZone = "Asia/Bishkek";

    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    private final UserRepository userRepository;
    private final PerfumeRepository perfumeRepository;
    private final BottleRepository bottleRepository;
    private final CashShiftRepository cashShiftRepository;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final ExpenseRepository expenseRepository;
    private final StockMovementRepository stockMovementRepository;
    private final AuditLogRepository auditLogRepository;

    @Value("${app.seed-test-data:false}")
    private boolean seedTestData;

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedTestData) {
            log.info("Test data seeding skipped: APP_SEED_TEST_DATA=false");
            return;
        }
        jdbcTemplate.execute("SELECT pg_advisory_xact_lock(4342105, 2)");
        if (auditLogRepository.existsByActionAndEntityType(MARKER_ACTION, MARKER_ENTITY_TYPE)) {
            log.info("Full test data seeding skipped: marker already exists");
            return;
        }

        User admin = findActiveUser(Role.ADMIN)
                .orElseThrow(() -> new IllegalStateException("Cannot seed test data: active ADMIN user not found"));
        User trader = findActiveUser(Role.TRADER)
                .orElseThrow(() -> new IllegalStateException("Cannot seed test data: active TRADER user not found"));

        if (perfumeRepository.findBySkuIgnoreCase("BAY-SEED-001").isPresent()) {
            throw new IllegalStateException("Seed sale fixture already exists without marker; use a clean demo database");
        }
        Perfume sauvage = activePerfume("BAY-SEED-001", "Dior", "Sauvage EDT", 100, "6500.00", "8500.00", 240, 30, 500);
        activePerfume("BAY-SEED-002", "Chanel", "Bleu de Chanel EDP", 100, "7800.00", "10500.00", 180, 40, 400);
        activePerfume("BAY-SEED-003", "Tom Ford", "Ombre Leather EDP", 50, "9800.00", "13500.00", 18, 25, 200);
        activePerfume("BAY-SEED-004", "Maison Francis Kurkdjian", "Baccarat Rouge 540", 70, "12000.00", "16500.00", 95, 20, 250);
        activePerfume("BAY-SEED-006", "Versace", "Eros Pour Femme", 100, "5400.00", "7900.00", 0, 20, 150);
        archivedPerfume("BAY-SEED-005", "Archive", "Old Test Perfume", 50, "1000.00", "1500.00", 0, 1, 100);
        activeBottle("BTL-005", "Флакончик 5 мл", 5, "20.00", "50.00", 120, 20);
        activeBottle("BTL-010", "Флакончик 10 мл", 10, "30.00", "70.00", 90, 20);
        activeBottle("BTL-030", "Флакончик 30 мл", 30, "60.00", "120.00", 35, 10);
        activeBottle("BTL-050", "Флакончик 50 мл", 50, "80.00", "160.00", 20, 5);

        OffsetDateTime now = OffsetDateTime.now(ZoneId.of(businessTimeZone));
        CashShift shift = createClosedShift(trader.getId(), now);
        Sale sale = createSale(shift.getId(), trader.getId(), sauvage, now.minusHours(2));
        createExpense(admin.getId(), shift.getId(), now.minusMinutes(90));
        closeShiftWithExpectedCash(shift, sale.getTotalAmount());
        createAudit(admin.getId(), MARKER_ACTION, MARKER_ENTITY_TYPE, null,
                "Тестовые данные обновлены: ходовые товары, low stock, закончившийся парфюм, архив, продажа 10 мл и расход.");

        log.info("Test data seeded successfully. Admin={}, trader={}", admin.getEmail(), trader.getEmail());
    }

    private Optional<User> findActiveUser(Role role) {
        return userRepository.findAll().stream()
                .filter(user -> user.getRole() == role)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .min(Comparator.comparing(User::getId));
    }

    private Perfume activePerfume(String sku,
                                  String brand,
                                  String name,
                                  int volumeMl,
                                  String purchasePrice,
                                  String salePrice,
                                  int stockQuantity,
                                  int minStockQuantity,
                                  int maxSaleVolumeMl) {
        var existing = perfumeRepository.findBySkuIgnoreCase(sku);
        if (existing.isPresent()) return existing.get();
        Perfume perfume = findOrCreatePerfume(sku, brand, name, volumeMl, purchasePrice, salePrice, stockQuantity, minStockQuantity, maxSaleVolumeMl);
        perfume.setStatus(PerfumeStatus.ACTIVE);
        return perfumeRepository.save(perfume);
    }

    private Perfume archivedPerfume(String sku,
                                    String brand,
                                    String name,
                                    int volumeMl,
                                    String purchasePrice,
                                    String salePrice,
                                    int stockQuantity,
                                    int minStockQuantity,
                                    int maxSaleVolumeMl) {
        var existing = perfumeRepository.findBySkuIgnoreCase(sku);
        if (existing.isPresent()) return existing.get();
        Perfume perfume = findOrCreatePerfume(sku, brand, name, volumeMl, purchasePrice, salePrice, stockQuantity, minStockQuantity, maxSaleVolumeMl);
        perfume.setStatus(PerfumeStatus.ARCHIVED);
        return perfumeRepository.save(perfume);
    }

    private Perfume findOrCreatePerfume(String sku,
                                        String brand,
                                        String name,
                                        int volumeMl,
                                        String purchasePrice,
                                        String salePrice,
                                        int stockQuantity,
                                        int minStockQuantity,
                                        int maxSaleVolumeMl) {
        Perfume perfume = perfumeRepository.findBySkuIgnoreCase(sku)
                .orElseGet(() -> {
                    Perfume created = new Perfume();
                    created.setSku(sku);
                    created.setStatus(PerfumeStatus.ACTIVE);
                    return created;
                });

        BigDecimal oldStock = perfume.getId() == null || perfume.getStockQuantity() == null ? BigDecimal.ZERO : perfume.getStockQuantity();
        perfume.setBrand(brand);
        perfume.setName(name);
        perfume.setVolumeMl(volumeMl);
        perfume.setPurchasePrice(money(purchasePrice));
        perfume.setSalePrice(money(salePrice));
        perfume.setStockQuantity(stockQuantity);
        perfume.setMinStockQuantity(minStockQuantity);
        perfume.setMaxSaleVolumeMl(maxSaleVolumeMl);

        Perfume saved = perfumeRepository.save(perfume);
        BigDecimal delta = BigDecimal.valueOf(stockQuantity).subtract(oldStock);
        if (delta.signum() != 0) {
            createStockMovement(saved.getId(), delta, "Обновление тестовых остатков для ручной проверки", "TEST_DATA", saved.getId(), null);
        }
        return saved;
    }


    private Bottle activeBottle(String sku,
                                String name,
                                int volumeMl,
                                String purchasePrice,
                                String salePrice,
                                int stockQuantity,
                                int minStockQuantity) {
        var existing = bottleRepository.findBySkuIgnoreCase(sku);
        if (existing.isPresent()) return existing.get();
        Bottle bottle = bottleRepository.findBySkuIgnoreCase(sku)
                .orElseGet(() -> {
                    Bottle created = new Bottle();
                    created.setSku(sku);
                    created.setStatus(PerfumeStatus.ACTIVE);
                    return created;
                });
        bottle.setName(name);
        bottle.setVolumeMl(volumeMl);
        bottle.setPurchasePrice(money(purchasePrice));
        bottle.setSalePrice(money(salePrice));
        bottle.setStockQuantity(stockQuantity);
        bottle.setMinStockQuantity(minStockQuantity);
        bottle.setStatus(PerfumeStatus.ACTIVE);
        return bottleRepository.save(bottle);
    }

    private CashShift createClosedShift(Long traderId, OffsetDateTime now) {
        OffsetDateTime openedAt = now.minusHours(3);

        CashShift shift = new CashShift();
        shift.setOpenedByUserId(traderId);
        shift.setBusinessDate(openedAt.atZoneSameInstant(ZoneId.of(businessTimeZone)).toLocalDate());
        shift.setDailyShiftNumber(nextDailyShiftNumber(openedAt));
        shift.setClosedByUserId(traderId);
        shift.setStatus(CashShiftStatus.CLOSED);
        shift.setOpeningCash(money("2000.00"));
        shift.setOpenedAt(openedAt);
        shift.setClosedAt(now.minusHours(1));
        shift.setClosingCash(money("9300.00"));
        return cashShiftRepository.save(shift);
    }

    private int nextDailyShiftNumber(OffsetDateTime openedAt) {
        return cashShiftRepository.findMaxDailyShiftNumber(openedAt.atZoneSameInstant(ZoneId.of(businessTimeZone)).toLocalDate()) + 1;
    }

    private Sale createSale(Long shiftId, Long traderId, Perfume perfume, OffsetDateTime createdAt) {
        int soldMl = Math.min(10, perfume.getStockQuantity().divide(new BigDecimal("0.6"), 0, java.math.RoundingMode.DOWN).intValue());
        if (soldMl < 1 || perfume.getStatus() != PerfumeStatus.ACTIVE) {
            throw new IllegalStateException("Seed fixture conflicts with existing perfume; use a clean demo database");
        }
        BigDecimal saleTotal = perfume.getSalePrice().multiply(BigDecimal.valueOf(soldMl));

        Sale sale = new Sale();
        sale.setShiftId(shiftId);
        sale.setTraderId(traderId);
        sale.setPaymentMethod(PaymentMethod.CASH);
        sale.setGrossAmount(saleTotal);
        sale.setDiscountPercent(BigDecimal.ZERO);
        sale.setDiscountAmount(BigDecimal.ZERO);
        sale.setTotalAmount(saleTotal);
        sale.setCashAmount(saleTotal);
        sale.setNonCashAmount(BigDecimal.ZERO);
        sale.setCreatedAt(createdAt);
        Sale savedSale = saleRepository.save(sale);

        SaleItem item = new SaleItem();
        item.setSaleId(savedSale.getId());
        item.setItemType(SaleItemType.PERFUME);
        item.setPerfumeId(perfume.getId());
        item.setQuantity(soldMl);
        item.setUnitPrice(perfume.getSalePrice());
        item.setPurchasePriceAtSale(perfume.getPurchasePrice().multiply(new BigDecimal("0.6")));
        item.setOilMl(BigDecimal.valueOf(soldMl).multiply(new BigDecimal("0.6")));
        item.setWaterMl(BigDecimal.valueOf(soldMl).multiply(new BigDecimal("0.4")));
        saleItemRepository.save(item);

        perfume.setStockQuantity(perfume.getStockQuantity().subtract(item.getOilMl()));
        perfumeRepository.save(perfume);
        createStockMovement(perfume.getId(), item.getOilMl().negate(), "Тестовая продажа 10 мл", "SALE", savedSale.getId(), traderId);
        createAudit(traderId, "TEST_SALE_CREATED", "SALE", savedSale.getId(), "Тестовая продажа для ручной проверки кассы и отчётов");
        return savedSale;
    }

    private Expense createExpense(Long adminId, Long shiftId, OffsetDateTime createdAt) {
        Expense expense = new Expense();
        expense.setTitle("Пакеты и упаковка");
        expense.setCategory("Операционные");
        expense.setAmount(money("1200.00"));
        expense.setComment("Тестовый расход для проверки отчётов");
        expense.setCreatedByUserId(adminId);
        expense.setCashShiftId(shiftId);
        expense.setCreatedAt(createdAt);
        Expense savedExpense = expenseRepository.save(expense);
        createAudit(adminId, "TEST_EXPENSE_CREATED", "EXPENSE", savedExpense.getId(), "Тестовый расход для ручной проверки");
        return savedExpense;
    }

    private void closeShiftWithExpectedCash(CashShift shift, BigDecimal saleTotal) {
        BigDecimal expenseTotal = money("1200.00");
        BigDecimal expectedCash = shift.getOpeningCash().add(saleTotal).subtract(expenseTotal);
        shift.setClosingCash(expectedCash);
        cashShiftRepository.save(shift);
        createAudit(shift.getClosedByUserId(), "TEST_CASH_SHIFT_CLOSED", "CASH_SHIFT", shift.getId(), "Тестовая закрытая смена для ручной проверки отчётов");
    }

    private void createStockMovement(Long perfumeId, BigDecimal delta, String reason, String sourceType, Long sourceId, Long actorId) {
        StockMovement movement = new StockMovement();
        movement.setPerfumeId(perfumeId);
        movement.setDelta(delta);
        movement.setReason(reason);
        movement.setSourceType(sourceType);
        movement.setSourceId(sourceId);
        movement.setCreatedByUserId(actorId);
        movement.setCreatedAt(OffsetDateTime.now());
        stockMovementRepository.save(movement);
    }

    private void createAudit(Long actorUserId, String action, String entityType, Long entityId, String details) {
        AuditLog log = new AuditLog();
        log.setActorUserId(actorUserId);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        log.setCreatedAt(OffsetDateTime.now());
        auditLogRepository.save(log);
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
