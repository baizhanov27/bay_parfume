package kz.bay.parfume.modules.inventory.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.inventory.dto.PerfumeRequest;
import kz.bay.parfume.modules.inventory.dto.PerfumeResponse;
import kz.bay.parfume.modules.inventory.dto.StockAdjustmentRequest;
import kz.bay.parfume.modules.inventory.domain.Perfume;
import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.inventory.persistence.PerfumeRepository;
import kz.bay.parfume.shared.security.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerfumeServiceTest {

    @Mock
    private PerfumeRepository perfumeRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private NotificationGateway notifications;
    @Mock
    private StockMovementService stockMovementService;

    @InjectMocks
    private PerfumeService perfumeService;

    @Test
    void update_rejectsDuplicateSkuIgnoringCase() {
        Perfume current = perfume(1L, "BAY-001", PerfumeStatus.ACTIVE);
        Perfume existing = perfume(2L, "BAY-002", PerfumeStatus.ACTIVE);
        when(perfumeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(current));
        when(perfumeRepository.findBySkuIgnoreCase("bay-002")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> perfumeService.update(1L, request("bay-002")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("SKU уже существует");
    }

    @Test
    void updateMetadataPreservesStockAfterInterveningSale() {
        Perfume current = perfume(1L, "BAY-001", PerfumeStatus.ACTIVE);
        current.setStockQuantity(80);
        when(perfumeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(current));
        when(perfumeRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var response = perfumeService.update(1L, request("BAY-001"));

        assertThat(response.stockQuantity()).isEqualByComparingTo("80");
        org.mockito.Mockito.verifyNoInteractions(stockMovementService);
        assertThat(perfumeService.updateImage(1L, null).stockQuantity()).isEqualByComparingTo("80");
        assertThat(current.getSalePrice()).isEqualByComparingTo("2500");
    }

    @Test
    void archiveAndRestore_changesStatusAndWritesAuditLog() {
        Perfume perfume = perfume(1L, "BAY-001", PerfumeStatus.ACTIVE);
        when(perfumeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(perfume));
        when(perfumeRepository.save(any(Perfume.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(42L);

            PerfumeResponse archived = perfumeService.archive(1L);
            assertThat(archived.status()).isEqualTo(PerfumeStatus.ARCHIVED);
            verify(auditLogService).log(42L, "PERFUME_ARCHIVED", "PERFUME", 1L, "BAY Noir");

            PerfumeResponse restored = perfumeService.restore(1L);
            assertThat(restored.status()).isEqualTo(PerfumeStatus.ACTIVE);
            verify(auditLogService).log(42L, "PERFUME_RESTORED", "PERFUME", 1L, "BAY Noir");
        }
    }


    @Test
    void create_normalizesSkuWritesAuditInitialStockMovementAndLowStockNotification() {
        when(perfumeRepository.existsBySkuIgnoreCase(" bay-003 ")).thenReturn(false);
        when(perfumeRepository.save(any(Perfume.class))).thenAnswer(invocation -> {
            Perfume perfume = invocation.getArgument(0);
            perfume.setId(3L);
            return perfume;
        });

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(42L);

            PerfumeResponse response = perfumeService.create(new PerfumeRequest(
                    " BAY ",
                    " Noir ",
                    50,
                    " bay-003 ",
                    new BigDecimal("1000.129"),
                    new BigDecimal("2500.125"),
                    2,
                    2,
                    5000
            ));

            assertThat(response.id()).isEqualTo(3L);
            assertThat(response.brand()).isEqualTo("BAY");
            assertThat(response.name()).isEqualTo("Noir");
            assertThat(response.sku()).isEqualTo("BAY-003");
            assertThat(response.purchasePrice()).isEqualByComparingTo("1000.13");
            assertThat(response.salePrice()).isEqualByComparingTo("2500.13");
            assertThat(response.status()).isEqualTo(PerfumeStatus.ACTIVE);
            verify(stockMovementService).record(3L, new BigDecimal("2"), "Начальный остаток", "PERFUME", 3L, 42L);
            verify(auditLogService).log(42L, "PERFUME_CREATED", "PERFUME", 3L, "BAY Noir");
            verify(notifications).notifyAdmins("Низкий остаток: BAY Noir — 2 мл.");
        }
    }

    @Test
    void create_rejectsNegativePrice() {
        assertThatThrownBy(() -> perfumeService.create(new PerfumeRequest(
                "BAY",
                "Noir",
                50,
                "BAY-004",
                new BigDecimal("-1"),
                new BigDecimal("2500"),
                1,
                1,
                5000
        )))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Закупочная цена за 1 мл должна быть не меньше 1");
    }

    @Test
    void adjustStock_rejectsNegativeFinalStock() {
        Perfume perfume = perfume(1L, "BAY-001", PerfumeStatus.ACTIVE);
        perfume.setStockQuantity(1);
        when(perfumeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(perfume));

        assertThatThrownBy(() -> perfumeService.adjustStock(1L, new StockAdjustmentRequest(2, "WRITE_OFF", null, "ошибка")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Остаток не может быть отрицательным");
    }

    @Test
    void adjustStock_updatesStockWritesMovementAndAuditLog() {
        Perfume perfume = perfume(1L, "BAY-001", PerfumeStatus.ACTIVE);
        perfume.setStockQuantity(5);
        when(perfumeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(perfume));
        when(perfumeRepository.save(any(Perfume.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(42L);

            PerfumeResponse response = perfumeService.adjustStock(1L, new StockAdjustmentRequest(3, "WRITE_OFF", null, "инвентаризация"));

            assertThat(response.stockQuantity()).isEqualByComparingTo("2");
            verify(stockMovementService).record(1L, new BigDecimal("-3"), "инвентаризация", "MANUAL_ADJUSTMENT", 1L, 42L);
            verify(auditLogService).log(42L, "PERFUME_STOCK_ADJUSTED", "PERFUME", 1L, "delta=-3; reason=инвентаризация");
            verify(notifications).notifyAdmins("Низкий остаток: BAY Noir — 2 мл.");
        }
    }

    private Perfume perfume(Long id, String sku, PerfumeStatus status) {
        Perfume perfume = new Perfume();
        perfume.setId(id);
        perfume.setBrand("BAY");
        perfume.setName("Noir");
        perfume.setVolumeMl(50);
        perfume.setSku(sku);
        perfume.setPurchasePrice(new BigDecimal("1000"));
        perfume.setSalePrice(new BigDecimal("2500"));
        perfume.setStockQuantity(10);
        perfume.setMinStockQuantity(2);
        perfume.setMaxSaleVolumeMl(5000);
        perfume.setStatus(status);
        return perfume;
    }

    private kz.bay.parfume.modules.inventory.dto.PerfumeUpdateRequest request(String sku) {
        return new kz.bay.parfume.modules.inventory.dto.PerfumeUpdateRequest(
                "BAY",
                "Noir",
                50,
                sku,
                new BigDecimal("1000"),
                new BigDecimal("2500"),
                2,
                5000, null
        );
    }
}
