package kz.bay.parfume.service;

import kz.bay.parfume.dto.expense.ExpenseRequest;
import kz.bay.parfume.dto.expense.ExpenseResponse;
import kz.bay.parfume.entity.expense.Expense;
import kz.bay.parfume.enums.CashShiftStatus;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.CashShiftRepository;
import kz.bay.parfume.repository.ExpenseRepository;
import kz.bay.parfume.security.SecurityUtils;
import kz.bay.parfume.util.MoneyUtils;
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
    private final TelegramBotService telegramBotService;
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
        telegramBotService.notifyAdmins("Добавлен расход: " + saved.getTitle() + " — " + saved.getAmount() + " ⃀");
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
