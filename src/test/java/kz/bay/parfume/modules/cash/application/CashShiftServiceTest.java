package kz.bay.parfume.modules.cash.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.modules.reports.application.ReportService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.cash.dto.CashShiftResponse;
import kz.bay.parfume.modules.cash.dto.CloseShiftRequest;
import kz.bay.parfume.modules.cash.dto.OpenShiftRequest;
import kz.bay.parfume.modules.reports.dto.CashShiftReportResponse;
import kz.bay.parfume.modules.cash.domain.CashShift;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.shared.security.AuthenticatedUser;
import kz.bay.parfume.shared.security.SecurityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CashShiftServiceTest {

    @Mock
    private CashShiftRepository cashShiftRepository;
    @Mock
    private NotificationGateway notifications;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private ReportService reportService;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CashShiftService cashShiftService;

    @Test
    void balanceIncludesAllPaymentsForOwnShift() {
        CashShift shift = openShift(7L, new BigDecimal("1000"));
        shift.setOpenedByUserId(5L);
        when(cashShiftRepository.findById(7L)).thenReturn(Optional.of(shift));
        when(reportService.getCashShiftReport(7L)).thenReturn(report(7L, "8600", "0"));
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(5L, Role.TRADER));
            var balance = cashShiftService.getBalance(7L);
            assertThat(balance.balance()).isEqualByComparingTo("8600");
            assertThat(balance.sales()).isEqualByComparingTo("8000");
            assertThat(balance.expenses()).isEqualByComparingTo("400");
        }
    }

    @Test
    void balanceRejectsForeignShiftForTrader() {
        when(cashShiftRepository.findById(7L)).thenReturn(Optional.of(openShift(7L, BigDecimal.ZERO)));
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(5L, Role.TRADER));
            assertThatThrownBy(() -> cashShiftService.getBalance(7L)).isInstanceOf(ApiException.class);
            verifyNoInteractions(reportService);
        }
    }

    @Test
    void getCurrentShift_returnsOnlyCurrentUsersOpenShiftForTrader() {
        CashShift shift = openShift(7L, new BigDecimal("1000"));
        when(cashShiftRepository.findFirstByOpenedByUserIdAndStatusOrderByOpenedAtDesc(5L, CashShiftStatus.OPEN))
                .thenReturn(Optional.of(shift));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(5L, Role.TRADER));

            CashShiftResponse response = cashShiftService.getCurrentShift();

            assertThat(response.id()).isEqualTo(7L);
            verify(cashShiftRepository).findFirstByOpenedByUserIdAndStatusOrderByOpenedAtDesc(5L, CashShiftStatus.OPEN);
        }
    }

    @Test
    void getCurrentShift_returnsLatestOpenShiftForAdmin() {
        CashShift shift = openShift(8L, new BigDecimal("2000"));
        when(cashShiftRepository.findFirstByStatusOrderByOpenedAtDesc(CashShiftStatus.OPEN))
                .thenReturn(Optional.of(shift));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUser).thenReturn(authUser(9L, Role.ADMIN));

            CashShiftResponse response = cashShiftService.getCurrentShift();

            assertThat(response.id()).isEqualTo(8L);
            verify(cashShiftRepository).findFirstByStatusOrderByOpenedAtDesc(CashShiftStatus.OPEN);
        }
    }

    @Test
    void open_createsOpenShiftAndWritesAuditLog() {
        when(cashShiftRepository.existsByStatus(CashShiftStatus.OPEN)).thenReturn(false);
        when(cashShiftRepository.findMaxDailyShiftNumber(any())).thenReturn(0);
        when(cashShiftRepository.saveAndFlush(any(CashShift.class))).thenAnswer(invocation -> {
            CashShift shift = invocation.getArgument(0);
            shift.setId(10L);
            return shift;
        });

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(5L);

            CashShiftResponse response = cashShiftService.open(new OpenShiftRequest(new BigDecimal("1000.125")));

            assertThat(response.id()).isEqualTo(10L);
            assertThat(response.openedByUserId()).isEqualTo(5L);
            assertThat(response.status()).isEqualTo(CashShiftStatus.OPEN);
            assertThat(response.openingCash()).isEqualByComparingTo("1000.13");
            assertThat(response.dailyShiftNumber()).isEqualTo(1);
            assertThat(response.openedAt()).isNotNull();
            verify(auditLogService).log(5L, "CASH_SHIFT_OPENED", "CASH_SHIFT", 10L, "openingCash=1000.13");
            verify(notifications).notifyAdmins(org.mockito.ArgumentMatchers.matches("Касса открыта\\. .*начальная сумма: 1000\\.13 сом"));
        }
    }

    @Test
    void open_rejectsNegativeOpeningCash() {
        assertThatThrownBy(() -> cashShiftService.open(new OpenShiftRequest(new BigDecimal("-1"))))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Начальная сумма не может быть отрицательной");

        verifyNoInteractions(cashShiftRepository, auditLogService, notifications);
    }

    @Test
    void open_rejectsSecondOpenShiftForSameUser() {
        when(cashShiftRepository.existsByStatus(CashShiftStatus.OPEN)).thenReturn(true);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(5L);

            assertThatThrownBy(() -> cashShiftService.open(new OpenShiftRequest(BigDecimal.ZERO)))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("Касса уже открыта");
        }

        verify(cashShiftRepository, never()).saveAndFlush(any());
    }

    @Test
    void close_closesShiftWritesAuditAndNotifiesAdmins() {
        CashShift shift = openShift(7L, new BigDecimal("1000"));
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));
        when(cashShiftRepository.save(any(CashShift.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reportService.getCashShiftReport(7L)).thenReturn(report(7L, "8600", "3000"));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(9L);
            security.when(SecurityUtils::currentUser).thenReturn(Optional.of(authUser(9L, Role.ADMIN)));

            CashShiftResponse response = cashShiftService.close(7L, new CloseShiftRequest(new BigDecimal("5600"), "OK"));

            assertThat(response.status()).isEqualTo(CashShiftStatus.CLOSED);
            assertThat(response.closedByUserId()).isEqualTo(9L);
            assertThat(response.closingCash()).isEqualByComparingTo("5600.00");
            assertThat(response.closedAt()).isNotNull();
            verify(auditLogService).log(9L, "CASH_SHIFT_CLOSED", "CASH_SHIFT", 7L,
                    "closingCash=5600.00; expectedCash=8600; difference=3000; comment=OK");
            verify(notifications).notifyAdmins("Касса закрыта. Смена №7, продавец: #1"
                    + "\nНачальная сумма: 1000.00 сом"
                    + "\nПродажи (наличные, карта, перевод, смешанные): 8000.00 сом"
                    + "\nРасходы из кассы этой смены: 400.00 сом"
                    + "\nОжидаемый общий остаток (все оплаты): 8600.00 сом"
                    + "\nФактическая общая сумма: 5600.00 сом"
                    + "\nРасхождение (ожидается − факт): 3000.00 сом");
        }
    }

    @Test
    void close_rejectsAlreadyClosedShift() {
        CashShift shift = openShift(7L, BigDecimal.ZERO);
        shift.setStatus(CashShiftStatus.CLOSED);
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));

        assertThatThrownBy(() -> cashShiftService.close(7L, new CloseShiftRequest(BigDecimal.ZERO, null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Кассовая смена уже закрыта");

        verify(cashShiftRepository, never()).saveAndFlush(any());
        verifyNoInteractions(reportService, notifications, auditLogService);
    }

    @Test
    void close_rejectsTraderClosingAnotherUsersShift() {
        CashShift shift = openShift(7L, BigDecimal.ZERO);
        shift.setOpenedByUserId(99L);
        when(cashShiftRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(shift));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(5L);
            security.when(SecurityUtils::currentUser).thenReturn(Optional.of(authUser(5L, Role.TRADER)));

            assertThatThrownBy(() -> cashShiftService.close(7L, new CloseShiftRequest(BigDecimal.ZERO, null)))
                    .isInstanceOf(ApiException.class)
                    .hasMessageContaining("Эту кассовую смену может закрыть только продавец");
        }

        verify(cashShiftRepository, never()).saveAndFlush(any());
        verifyNoInteractions(reportService, notifications, auditLogService);
    }


    private AuthenticatedUser authUser(Long id, Role role) {
        return new AuthenticatedUser(id, role.name() + " User", "user" + id + "@bay.kz", "hash", role, true, true);
    }


    private CashShift openShift(Long id, BigDecimal openingCash) {
        CashShift shift = new CashShift();
        shift.setId(id);
        shift.setOpenedByUserId(1L);
        shift.setDailyShiftNumber(7);
        shift.setStatus(CashShiftStatus.OPEN);
        shift.setOpeningCash(openingCash);
        shift.setOpenedAt(OffsetDateTime.parse("2026-07-05T09:00:00+06:00"));
        return shift;
    }

    private CashShiftReportResponse report(Long shiftId, String expectedCash, String difference) {
        return new CashShiftReportResponse(
                shiftId,
                CashShiftStatus.CLOSED,
                1L,
                9L,
                OffsetDateTime.parse("2026-07-05T09:00:00+06:00"),
                OffsetDateTime.parse("2026-07-05T18:00:00+06:00"),
                2L,
                3,
                1,
                new BigDecimal("1000"),
                new BigDecimal("5000"),
                new BigDecimal("8000"),
                new BigDecimal("3200"),
                new BigDecimal("400"),
                new BigDecimal("4800"),
                new BigDecimal("4400"),
                new BigDecimal(expectedCash),
                new BigDecimal("5600"),
                new BigDecimal(difference)
        );
    }
}
