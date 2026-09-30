package kz.bay.parfume.modules.sales.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.modules.settings.application.SettingsService;
import kz.bay.parfume.modules.inventory.application.StockMovementService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.sales.dto.SaleItemRequest;
import kz.bay.parfume.modules.sales.dto.SaleRequest;
import kz.bay.parfume.modules.sales.dto.SaleResponse;
import kz.bay.parfume.modules.cash.domain.CashShift;
import kz.bay.parfume.modules.inventory.domain.Perfume;
import kz.bay.parfume.modules.sales.domain.Sale;
import kz.bay.parfume.modules.sales.domain.SaleItem;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
import kz.bay.parfume.modules.sales.domain.PaymentMethod;
import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.inventory.persistence.BottleRepository;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.inventory.persistence.PerfumeRepository;
import kz.bay.parfume.modules.sales.persistence.SaleItemRepository;
import kz.bay.parfume.modules.sales.persistence.SaleRepository;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.shared.security.AuthenticatedUser;
import kz.bay.parfume.shared.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaleServiceTest {

    @BeforeEach
    void setUpDiscountSettings() {
        org.mockito.Mockito.lenient().when(settingsService.getMaxSaleDiscountPercent()).thenReturn(new BigDecimal("20.00"));
    }

    @Mock
    private SaleRepository saleRepository;
    @Mock
    private SaleItemRepository saleItemRepository;
    @Mock
    private CashShiftRepository cashShiftRepository;
    @Mock
    private PerfumeRepository perfumeRepository;
    @Mock
    private BottleRepository bottleRepository;
    @Mock
    private NotificationGateway notifications;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private StockMovementService stockMovementService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SettingsService settingsService;

    @InjectMocks
    private SaleService saleService;


    @Test
    void createRejectsComputedTotalOverflowBeforeSavingSaleOrStock() {
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(openShift(7L)));
        var perfume = activePerfume(3L, 10, "EXPENSIVE", BigDecimal.ONE, new BigDecimal("999999999999.99"));
        when(perfumeRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(perfume));
        var request = new SaleRequest(7L, PaymentMethod.CASH, null, null, null, null,
                List.of(new SaleItemRequest(3L, 2)), BigDecimal.ONE);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));
            assertThatThrownBy(() -> saleService.create(request)).isInstanceOf(ApiException.class)
                    .hasMessageContaining("предел");
        }
        assertThat(perfume.getStockQuantity()).isEqualByComparingTo("10");
        verify(saleRepository, never()).save(any());
        verify(perfumeRepository, never()).save(any());
    }

    @Test
    void create_returnsExistingSaleForRepeatedIdempotencyKey() {
        Sale existing = sale(44L, 15L);
        existing.setRequestHash(SaleRequestFingerprint.of(confirmed(new SaleRequest(7L, PaymentMethod.CASH, null, null, List.of(new SaleItemRequest(3L, 1))))));
        when(saleRepository.findByTraderIdAndIdempotencyKey(15L, "sale_request_1234567890"))
                .thenReturn(Optional.of(existing));
        when(saleItemRepository.findAllBySaleId(44L)).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            SaleResponse response = saleService.create(confirmed(new SaleRequest(
                    7L,
                    PaymentMethod.CASH,
                    null,
                    null,
                    List.of(new SaleItemRequest(3L, 1))
            )), "sale_request_1234567890");

            assertThat(response.id()).isEqualTo(44L);
            verify(cashShiftRepository, never()).findByIdForUpdate(any());
            verify(saleRepository, never()).save(any());
            verify(perfumeRepository, never()).findByIdForUpdate(any());
        }
    }

    @Test
    void create_rejectsMalformedIdempotencyKeyBeforeWriting() {
        assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(
                7L,
                PaymentMethod.CASH,
                null,
                null,
                List.of(new SaleItemRequest(3L, 1))
        )), "short"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Idempotency-Key");

        verify(cashShiftRepository, never()).findByIdForUpdate(any());
        verify(saleRepository, never()).save(any());
    }


    @Test
    void findAll_filtersSalesForTrader() {
        Sale ownSale = sale(1L, 15L);
        when(saleRepository.findAllByTraderIdOrderByCreatedAtDesc(15L)).thenReturn(List.of(ownSale));
        when(saleItemRepository.findAllBySaleId(1L)).thenReturn(List.of());
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            List<SaleResponse> response = saleService.findAll();

            assertThat(response).hasSize(1);
            assertThat(response.getFirst().traderId()).isEqualTo(15L);
            verify(saleRepository).findAllByTraderIdOrderByCreatedAtDesc(15L);
            verify(saleRepository, never()).findAllByOrderByCreatedAtDesc();
        }
    }

    @Test
    void findById_rejectsTraderReadingAnotherTraderSale() {
        when(saleRepository.findById(1L)).thenReturn(Optional.of(sale(1L, 99L)));
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            assertThatThrownBy(() -> saleService.findById(1L))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("TRADER может видеть только свои продажи");
        }
    }

    @Test
    void create_usesPessimisticShiftLockToSerializeWithClose() {
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(
                7L,
                PaymentMethod.CASH,
                null,
                null,
                List.of(new SaleItemRequest(3L, 1))
        ))))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Кассовая смена не найдена");

        verify(cashShiftRepository).findByIdForUpdate(7L);
        verify(cashShiftRepository, never()).findById(7L);
        verify(saleRepository, never()).save(any());
    }

    @Test
    void create_decreasesStockAndUsesBackendPrice() {
        CashShift shift = openShift(7L);
        Perfume perfume = activePerfume(3L, 10, "BAY-001", new BigDecimal("1000"), new BigDecimal("2500"));
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));
        when(perfumeRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(perfume));
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            if (sale.getId() == null) {
                sale.setId(99L);
            }
            return sale;
        });
        when(saleItemRepository.save(any(SaleItem.class))).thenAnswer(invocation -> {
            SaleItem item = invocation.getArgument(0);
            item.setId(1L);
            return item;
        });
        when(saleItemRepository.findAllBySaleId(99L)).thenAnswer(invocation -> {
            SaleItem item = new SaleItem();
            item.setId(1L);
            item.setSaleId(99L);
            item.setPerfumeId(3L);
            item.setQuantity(2);
            item.setUnitPrice(new BigDecimal("2500.00"));
            item.setPurchasePriceAtSale(new BigDecimal("1000.00"));
            return List.of(item);
        });
        when(perfumeRepository.findLabelsByIdIn(List.of(3L))).thenReturn(List.of(new kz.bay.parfume.modules.inventory.domain.InventoryLabel(perfume.getId(),perfume.getBrand(),perfume.getName(),perfume.getSku())));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            SaleResponse response = saleService.create(confirmed(new SaleRequest(
                    7L,
                    PaymentMethod.CARD,
                    null,
                    null,
                    List.of(new SaleItemRequest(3L, 2))
            )));

            assertThat(response.totalAmount()).isEqualByComparingTo("5000.00");
            assertThat(response.cashAmount()).isEqualByComparingTo("0.00");
            assertThat(response.nonCashAmount()).isEqualByComparingTo("5000.00");
            assertThat(response.items()).hasSize(1);
            assertThat(response.items().getFirst().lineTotal()).isEqualByComparingTo("5000.00");
            assertThat(perfume.getStockQuantity()).isEqualByComparingTo("8.8");
            var captured = org.mockito.ArgumentCaptor.forClass(SaleItem.class);
            verify(saleItemRepository).save(captured.capture());
            assertThat(captured.getValue().getOilMl()).isEqualByComparingTo("1.2");
            assertThat(captured.getValue().getWaterMl()).isEqualByComparingTo("0.8");
            assertThat(captured.getValue().getPurchasePriceAtSale()).isEqualByComparingTo("600");
            verify(stockMovementService).record(3L, new BigDecimal("1.2").negate(), "Продажа", "SALE", 99L, 15L);
            verify(perfumeRepository).save(perfume);
        }
    }

    @Test
    void create_persistsValidMixedPaymentBreakdown() {
        CashShift shift = openShift(7L);
        Perfume perfume = activePerfume(3L, 10, "BAY-001", new BigDecimal("1000"), new BigDecimal("2500"));
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));
        when(perfumeRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(perfume));
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            if (sale.getId() == null) sale.setId(99L);
            return sale;
        });
        when(saleItemRepository.save(any(SaleItem.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(saleItemRepository.findAllBySaleId(99L)).thenReturn(List.of(saleItem(99L, 3L, 2)));
        when(perfumeRepository.findLabelsByIdIn(List.of(3L))).thenReturn(List.of(new kz.bay.parfume.modules.inventory.domain.InventoryLabel(perfume.getId(),perfume.getBrand(),perfume.getName(),perfume.getSku())));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            SaleResponse response = saleService.create(confirmed(new SaleRequest(
                    7L,
                    PaymentMethod.MIXED,
                    null,
                    null,
                    new BigDecimal("2000.00"),
                    new BigDecimal("3000.00"),
                    List.of(new SaleItemRequest(3L, 2))
            )));

            assertThat(response.totalAmount()).isEqualByComparingTo("5000.00");
            assertThat(response.cashAmount()).isEqualByComparingTo("2000.00");
            assertThat(response.nonCashAmount()).isEqualByComparingTo("3000.00");
        }
    }

    @Test
    void create_rejectsMixedPaymentWhenPartsDoNotMatchTotal() {
        CashShift shift = openShift(7L);
        Perfume perfume = activePerfume(3L, 10, "BAY-001", new BigDecimal("1000"), new BigDecimal("2500"));
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));
        when(perfumeRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(perfume));
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            if (sale.getId() == null) sale.setId(99L);
            return sale;
        });
        when(saleItemRepository.save(any(SaleItem.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(
                    7L,
                    PaymentMethod.MIXED,
                    null,
                    null,
                    new BigDecimal("1000.00"),
                    new BigDecimal("3000.00"),
                    List.of(new SaleItemRequest(3L, 2))
            ))))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("должна совпадать с суммой к оплате");
            verify(notifications, never()).notifyAdmins(any());
        }
    }

    @Test
    void create_rejectsSaleWhenStockIsNotEnough() {
        CashShift shift = openShift(7L);
        Perfume perfume = activePerfume(3L, 1, "BAY-001", new BigDecimal("1000"), new BigDecimal("2500"));
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));
        when(perfumeRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(perfume));
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            sale.setId(99L);
            return sale;
        });

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(
                    7L,
                    PaymentMethod.CASH,
                    null,
                    null,
                    List.of(new SaleItemRequest(3L, 2))
            ))))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("Недостаточно остатка");

            assertThat(perfume.getStockQuantity()).isEqualByComparingTo("1");
            verify(saleItemRepository, never()).save(any());
            verify(perfumeRepository, never()).save(perfume);
        }
    }


    @Test
    void create_rejectsDuplicatePerfumeRowsBeforeSavingSale() {
        assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(
                7L,
                PaymentMethod.CASH,
                null,
                null,
                List.of(new SaleItemRequest(3L, 1), new SaleItemRequest(3L, 1))
                ))))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Один и тот же товар нельзя передавать в продаже несколькими строками");

        verify(saleRepository, never()).save(any());
    }

    @Test
    void create_rejectsSaleWhenShiftIsClosed() {
        CashShift shift = openShift(7L);
        shift.setStatus(CashShiftStatus.CLOSED);
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));

        assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(
                7L,
                PaymentMethod.CARD,
                null,
                null,
                List.of(new SaleItemRequest(3L, 1))
        ))))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Продажу можно провести только в открытой смене");

        verify(saleRepository, never()).save(any());
        verify(perfumeRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void create_rejectsArchivedPerfumeAndKeepsStock() {
        CashShift shift = openShift(7L);
        Perfume perfume = activePerfume(3L, 10, "BAY-001", new BigDecimal("1000"), new BigDecimal("2500"));
        perfume.setStatus(PerfumeStatus.ARCHIVED);
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            sale.setId(99L);
            return sale;
        });
        when(perfumeRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(perfume));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(
                    7L,
                    PaymentMethod.CASH,
                    null,
                    null,
                    List.of(new SaleItemRequest(3L, 1))
            ))))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("Парфюм архивирован");

            assertThat(perfume.getStockQuantity()).isEqualByComparingTo("10");
            verify(saleItemRepository, never()).save(any());
            verify(perfumeRepository, never()).save(perfume);
        }
    }

    @Test
    void create_sendsLowStockNotificationAfterSale() {
        CashShift shift = openShift(7L);
        Perfume perfume = activePerfume(3L, 2, "BAY-001", new BigDecimal("1000"), new BigDecimal("2500"));
        perfume.setMinStockQuantity(2);
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));
        when(perfumeRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(perfume));
        when(saleRepository.save(any(Sale.class))).thenAnswer(invocation -> {
            Sale sale = invocation.getArgument(0);
            if (sale.getId() == null) {
                sale.setId(99L);
            }
            return sale;
        });
        when(saleItemRepository.save(any(SaleItem.class))).thenAnswer(invocation -> {
            SaleItem item = invocation.getArgument(0);
            item.setId(1L);
            return item;
        });
        when(saleItemRepository.findAllBySaleId(99L)).thenReturn(List.of(saleItem(99L, 3L, 1)));
        when(perfumeRepository.findLabelsByIdIn(List.of(3L))).thenReturn(List.of(new kz.bay.parfume.modules.inventory.domain.InventoryLabel(perfume.getId(),perfume.getBrand(),perfume.getName(),perfume.getSku())));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            saleService.create(confirmed(new SaleRequest(7L, PaymentMethod.CASH, null, null, List.of(new SaleItemRequest(3L, 1)))));

            assertThat(perfume.getStockQuantity()).isEqualByComparingTo("1.4");
            verify(notifications).notifyAdmins("Низкий остаток после продажи: BAY Noir — 1.4 мл.");
            verify(notifications, never()).notifyAdmins(org.mockito.ArgumentMatchers.startsWith("Проведена продажа."));
        }
    }


    @Test
    void create_rejectsTraderSellingInAnotherUsersShift() {
        CashShift shift = openShift(7L);
        shift.setOpenedByUserId(99L);
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));

            assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(
                    7L,
                    PaymentMethod.CASH,
                    null,
                    null,
                    List.of(new SaleItemRequest(3L, 1))
            ))))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("TRADER может проводить продажи только в своей кассовой смене");
        }

        verify(saleRepository, never()).save(any());
        verify(perfumeRepository, never()).findByIdForUpdate(any());
    }


    @Test
    void changedPriceRejectsBeforeAnySaleOrStockWrite() {
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(openShift(7L)));
        Perfume perfume = activePerfume(3L, 10, "BAY-001", new BigDecimal("1000"), new BigDecimal("3000"));
        when(perfumeRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(perfume));
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));
            assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(7L, PaymentMethod.CASH, null, null,
                    List.of(new SaleItemRequest(3L, 2))))))
                    .isInstanceOfSatisfying(ApiException.class, error -> {
                        assertThat(error.getStatus()).isEqualTo(org.springframework.http.HttpStatus.CONFLICT);
                        assertThat(error.getCode()).isEqualTo("SALE_PRICE_CHANGED");
                    });
        }
        assertThat(perfume.getStockQuantity()).isEqualByComparingTo("10");
        verify(saleRepository, never()).save(any());
        verify(saleItemRepository, never()).save(any());
        verify(perfumeRepository, never()).save(any());
        org.mockito.Mockito.verifyNoInteractions(notifications, stockMovementService);
    }

    @Test
    void sameKeyWithChangedPayloadIsConflict() {
        SaleRequest original = confirmed(new SaleRequest(7L, PaymentMethod.CASH, null, null, List.of(new SaleItemRequest(3L, 1))));
        Sale existing = sale(44L, 15L);
        existing.setRequestHash(SaleRequestFingerprint.of(original));
        when(saleRepository.findByTraderIdAndIdempotencyKey(15L, "sale_request_1234567890")).thenReturn(Optional.of(existing));
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(15L, Role.TRADER));
            assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(7L, PaymentMethod.CARD, null, null,
                    List.of(new SaleItemRequest(3L, 1)))), "sale_request_1234567890"))
                    .isInstanceOfSatisfying(ApiException.class, error -> assertThat(error.getCode()).isEqualTo("SALE_IDEMPOTENCY_CONFLICT"));
        }
        verify(saleRepository, never()).save(any());
        org.mockito.Mockito.verifyNoInteractions(cashShiftRepository, perfumeRepository);
    }

    @Test
    void blankIdempotencyKeyIsRejected() {
        assertThatThrownBy(() -> saleService.create(confirmed(new SaleRequest(7L, PaymentMethod.CASH, null, null,
                List.of(new SaleItemRequest(3L, 1)))), "   ")).isInstanceOf(ApiException.class);
        org.mockito.Mockito.verifyNoInteractions(saleRepository);
    }

    private SaleRequest confirmed(SaleRequest request) {
        BigDecimal total = request.items().stream()
                .map(item -> new BigDecimal("2500").multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SaleRequest(request.shiftId(), request.paymentMethod(), request.discountAmount(),
                request.discountPercent(), request.cashAmount(), request.nonCashAmount(), request.items(), total);
    }

    private AuthenticatedUser authUser(Long id, Role role) {
        return new AuthenticatedUser(id, role.name() + " User", "user" + id + "@bay.kz", "hash", role, true, true);
    }

    private Sale sale(Long id, Long traderId) {
        Sale sale = new Sale();
        sale.setId(id);
        sale.setShiftId(7L);
        sale.setTraderId(traderId);
        sale.setPaymentMethod(PaymentMethod.CASH);
        sale.setGrossAmount(BigDecimal.ZERO);
        sale.setDiscountPercent(BigDecimal.ZERO);
        sale.setDiscountAmount(BigDecimal.ZERO);
        sale.setTotalAmount(BigDecimal.ZERO);
        return sale;
    }

    private SaleItem saleItem(Long saleId, Long perfumeId, int quantity) {
        SaleItem item = new SaleItem();
        item.setId(1L);
        item.setSaleId(saleId);
        item.setPerfumeId(perfumeId);
        item.setQuantity(quantity);
        item.setUnitPrice(new BigDecimal("2500.00"));
        item.setPurchasePriceAtSale(new BigDecimal("1000.00"));
        return item;
    }

    private CashShift openShift(Long id) {
        CashShift shift = new CashShift();
        shift.setId(id);
        shift.setOpenedByUserId(15L);
        shift.setDailyShiftNumber(7);
        shift.setStatus(CashShiftStatus.OPEN);
        shift.setOpeningCash(BigDecimal.ZERO);
        return shift;
    }

    private Perfume activePerfume(Long id, int stock, String sku, BigDecimal purchasePrice, BigDecimal salePrice) {
        Perfume perfume = new Perfume();
        perfume.setId(id);
        perfume.setBrand("BAY");
        perfume.setName("Noir");
        perfume.setSku(sku);
        perfume.setStatus(PerfumeStatus.ACTIVE);
        perfume.setStockQuantity(stock);
        perfume.setMinStockQuantity(1);
        perfume.setMaxSaleVolumeMl(5000);
        perfume.setPurchasePrice(purchasePrice);
        perfume.setSalePrice(salePrice);
        return perfume;
    }
}
