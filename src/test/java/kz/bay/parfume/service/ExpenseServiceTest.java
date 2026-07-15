package kz.bay.parfume.service;

import kz.bay.parfume.dto.expense.ExpenseRequest;
import kz.bay.parfume.dto.expense.ExpenseResponse;
import kz.bay.parfume.entity.cash.CashShift;
import kz.bay.parfume.entity.expense.Expense;
import kz.bay.parfume.enums.CashShiftStatus;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.CashShiftRepository;
import kz.bay.parfume.repository.ExpenseRepository;
import kz.bay.parfume.security.SecurityUtils;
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
    private TelegramBotService telegramBotService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private ExpenseService expenseService;

    @Test
    void create_attachesCurrentOpenShiftWritesAuditAndNotifiesAdmins() {
        CashShift shift = new CashShift();
        shift.setId(44L);
        when(cashShiftRepository.findFirstByOpenedByUserIdAndStatusOrderByOpenedAtDesc(9L, CashShiftStatus.OPEN)).thenReturn(Optional.of(shift));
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
                    "июль"
            ));

            assertThat(response.id()).isEqualTo(12L);
            assertThat(response.title()).isEqualTo("Аренда");
            assertThat(response.category()).isEqualTo("Операционный");
            assertThat(response.amount()).isEqualByComparingTo("1500.13");
            assertThat(response.createdByUserId()).isEqualTo(9L);
            assertThat(response.cashShiftId()).isEqualTo(44L);
            verify(auditLogService).log(9L, "EXPENSE_CREATED", "EXPENSE", 12L, "Аренда — 1500.13");
            verify(telegramBotService).notifyAdmins("Добавлен расход: Аренда — 1500.13 ⃀");
        }
    }

    @Test
    void create_rejectsZeroOrNegativeAmount() {
        assertThatThrownBy(() -> expenseService.create(new ExpenseRequest("Расход", "Категория", BigDecimal.ZERO, null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Сумма расхода должна быть не меньше 1");

        verifyNoInteractions(cashShiftRepository, telegramBotService, auditLogService);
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
