package kz.bay.parfume.modules.expenses.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.expenses.dto.ExpenseRequest;
import kz.bay.parfume.modules.expenses.dto.ExpenseResponse;
import kz.bay.parfume.modules.expenses.domain.Expense;
import kz.bay.parfume.modules.cash.domain.CashShiftStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.expenses.persistence.ExpenseRepository;
import kz.bay.parfume.shared.security.SecurityUtils;
import kz.bay.parfume.shared.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CashShiftRepository cashShiftRepository;
    private final NotificationGateway notifications;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<ExpenseResponse> findAll() {
        return expenseRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ExpenseResponse create(ExpenseRequest request) {
        if (request.amount().compareTo(BigDecimal.ONE) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Сумма расхода должна быть не меньше 1 ⃀");
        }
        Long actorId = SecurityUtils.requireCurrentUserId();

        Expense expense = new Expense();
        expense.setTitle(request.title().trim());
        expense.setCategory(request.category().trim());
        expense.setAmount(MoneyUtils.tenge(request.amount()));
        expense.setComment(request.comment());
        expense.setCreatedByUserId(actorId);
        cashShiftRepository.findFirstByOpenedByUserIdAndStatusOrderByOpenedAtDesc(actorId, CashShiftStatus.OPEN)
                .ifPresent(shift -> expense.setCashShiftId(shift.getId()));
        expense.setCreatedAt(OffsetDateTime.now());
        Expense saved = expenseRepository.save(expense);

        auditLogService.log(actorId, "EXPENSE_CREATED", "EXPENSE", saved.getId(), saved.getTitle() + " — " + saved.getAmount());
        notifications.notifyAdmins("Добавлен расход: " + saved.getTitle() + " — " + saved.getAmount() + " ⃀");
        return toResponse(saved);
    }

    private ExpenseResponse toResponse(Expense expense) {
        return new ExpenseResponse(
                expense.getId(),
                expense.getTitle(),
                expense.getCategory(),
                expense.getAmount(),
                expense.getComment(),
                expense.getCreatedByUserId(),
                expense.getCashShiftId(),
                expense.getCreatedAt()
        );
    }
}
