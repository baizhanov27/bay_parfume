package kz.bay.parfume.modules.expenses.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.expenses.dto.ExpenseRequest;
import kz.bay.parfume.modules.expenses.dto.ExpenseResponse;
import kz.bay.parfume.modules.cash.domain.CashShift;
import kz.bay.parfume.modules.expenses.domain.Expense;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.expenses.persistence.ExpenseRepository;
import kz.bay.parfume.shared.security.SecurityUtils;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;
    @Mock
    private CashShiftRepository cashShiftRepository;
    @Mock
    private NotificationGateway notifications;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private ExpenseService expenseService;

    @Test
    void rejectsExpenseAfterShiftClosedWithoutSaving() {
        CashShift shift = new CashShift();
        shift.setStatus(CashShiftStatus.CLOSED);
        when(cashShiftRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(shift));
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(9L);
            assertThatThrownBy(() -> expenseService.create(new ExpenseRequest("A", "B", BigDecimal.TEN, null,
                    ExpenseRequest.FundingSource.CASH_SHIFT, 44L))).isInstanceOf(ApiException.class);
        }
        verifyNoInteractions(expenseRepository, auditLogService, notifications);
    }

    @Test
    void externalExpenseNeverAttachesAnOpenShift() {
        when(expenseRepository.save(any())).thenAnswer(call -> call.getArgument(0));
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(9L);
            var response = expenseService.create(new ExpenseRequest("A", "B", BigDecimal.TEN, null,
                    ExpenseRequest.FundingSource.EXTERNAL, null));
            assertThat(response.cashShiftId()).isNull();
        }
        verifyNoInteractions(cashShiftRepository);
    }

    @Test
    void rejectsAmbiguousFundingSource() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(9L);
            for (var source : ExpenseRequest.FundingSource.values()) {
                Long id = source == ExpenseRequest.FundingSource.EXTERNAL ? 44L : null;
                assertThatThrownBy(() -> expenseService.create(new ExpenseRequest("A", "B", BigDecimal.TEN, null, source, id)))
                        .isInstanceOf(ApiException.class);
            }
        }
        verifyNoInteractions(cashShiftRepository, expenseRepository, auditLogService, notifications);
    }

    @Test
    void create_attachesCurrentOpenShiftWritesAuditAndNotifiesAdmins() {
        CashShift shift = new CashShift();
        shift.setId(44L);
        shift.setStatus(CashShiftStatus.OPEN);
        shift.setOpenedByUserId(22L);
        when(cashShiftRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(shift));
        when(expenseRepository.save(any(Expense.class))).thenAnswer(invocation -> {
            Expense expense = invocation.getArgument(0);
            expense.setId(12L);
            return expense;
        });

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(9L);

            ExpenseResponse response = expenseService.create(new ExpenseRequest(
                    "  Аренда  ",
                    "  Операционный  ",
                    new BigDecimal("1500.129"),
                    "июль", ExpenseRequest.FundingSource.CASH_SHIFT, 44L
            ));

            assertThat(response.id()).isEqualTo(12L);
            assertThat(response.title()).isEqualTo("Аренда");
            assertThat(response.category()).isEqualTo("Операционный");
            assertThat(response.amount()).isEqualByComparingTo("1500.13");
            assertThat(response.createdByUserId()).isEqualTo(9L);
            assertThat(response.cashShiftId()).isEqualTo(44L);
            verify(auditLogService).log(9L, "EXPENSE_CREATED", "EXPENSE", 12L, "Аренда — 1500.13");
            verify(notifications).notifyAdmins("Добавлен расход: Аренда — 1500.13 сом");
        }
    }

    @Test
    void create_rejectsZeroOrNegativeAmount() {
        assertThatThrownBy(() -> expenseService.create(new ExpenseRequest("Расход", "Категория", BigDecimal.ZERO, null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Сумма расхода должна быть не меньше 1");

        verifyNoInteractions(cashShiftRepository, notifications, auditLogService);
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void findAll_mapsExpensesToResponse() {
        Expense expense = new Expense();
        expense.setId(1L);
        expense.setTitle("Такси");
        expense.setCategory("Логистика");
        expense.setAmount(new BigDecimal("300"));
        expense.setComment("курьер");
        expense.setCreatedByUserId(8L);
        expense.setCashShiftId(4L);
        when(expenseRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(expense));

        List<ExpenseResponse> responses = expenseService.findAll();

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().title()).isEqualTo("Такси");
        assertThat(responses.getFirst().cashShiftId()).isEqualTo(4L);
    }
}
