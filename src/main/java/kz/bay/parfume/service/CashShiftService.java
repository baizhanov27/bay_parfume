package kz.bay.parfume.service;

import kz.bay.parfume.dto.cash.CashShiftResponse;
import kz.bay.parfume.dto.cash.CloseShiftRequest;
import kz.bay.parfume.dto.cash.OpenShiftRequest;
import kz.bay.parfume.dto.report.CashShiftReportResponse;
import kz.bay.parfume.entity.cash.CashShift;
import kz.bay.parfume.enums.CashShiftStatus;
import kz.bay.parfume.enums.Role;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.CashShiftRepository;
import kz.bay.parfume.security.SecurityUtils;
import kz.bay.parfume.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class CashShiftService {

    private final CashShiftRepository cashShiftRepository;
    private final TelegramBotService telegramBotService;
    private final AuditLogService auditLogService;
    private final ReportService reportService;

    @Transactional(readOnly = true)
    public CashShiftResponse getCurrentShift() {
        return cashShiftRepository.findFirstByStatusOrderByOpenedAtDesc(CashShiftStatus.OPEN)
                .map(this::toResponse)
                .orElse(null);
    }

    @Transactional
    public CashShiftResponse open(OpenShiftRequest request) {
        if (request.openingCash().compareTo(BigDecimal.ZERO) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Начальная сумма не может быть отрицательной");
        }
        if (cashShiftRepository.existsByStatus(CashShiftStatus.OPEN)) {
            throw new ApiException(HttpStatus.CONFLICT, "Уже есть открытая кассовая смена");
        }

        Long actorId = SecurityUtils.requireCurrentUserId();
        CashShift shift = new CashShift();
        shift.setOpenedByUserId(actorId);
        shift.setStatus(CashShiftStatus.OPEN);
        shift.setOpeningCash(MoneyUtils.tenge(request.openingCash()));
        shift.setOpenedAt(OffsetDateTime.now());
        CashShift saved = cashShiftRepository.save(shift);

        auditLogService.log(actorId, "CASH_SHIFT_OPENED", "CASH_SHIFT", saved.getId(), "openingCash=" + saved.getOpeningCash());
        return toResponse(saved);
    }

    @Transactional
    public CashShiftResponse close(Long shiftId, CloseShiftRequest request) {
        if (request.closingCash().compareTo(BigDecimal.ZERO) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Итоговая сумма не может быть отрицательной");
        }
        CashShift shift = cashShiftRepository.findById(shiftId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Кассовая смена не найдена"));
        if (shift.getStatus() == CashShiftStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Кассовая смена уже закрыта");
        }

        Long actorId = SecurityUtils.requireCurrentUserId();
        boolean traderClosingForeignShift = SecurityUtils.currentUser()
                .filter(user -> user.role() == Role.TRADER)
                .map(user -> !user.id().equals(shift.getOpenedByUserId()))
                .orElse(false);
        if (traderClosingForeignShift) {
            throw new ApiException(HttpStatus.FORBIDDEN, "TRADER может закрыть только свою кассовую смену");
        }

        shift.setClosedByUserId(actorId);
        shift.setClosingCash(MoneyUtils.tenge(request.closingCash()));
        shift.setClosedAt(OffsetDateTime.now());
        shift.setStatus(CashShiftStatus.CLOSED);
        CashShift saved = cashShiftRepository.save(shift);

        CashShiftReportResponse report = reportService.getCashShiftReport(saved.getId());
        auditLogService.log(actorId, "CASH_SHIFT_CLOSED", "CASH_SHIFT", saved.getId(), "closingCash=" + saved.getClosingCash() + "; expectedCash=" + report.expectedCash() + "; difference=" + report.difference() + "; comment=" + request.comment());
        telegramBotService.notifyAdmins("Касса закрыта. Смена №" + saved.getId()
                + ", факт: " + saved.getClosingCash()
                + ", ожидаемая касса: " + report.expectedCash()
                + ", расхождение: " + report.difference());
        return toResponse(saved);
    }

    private CashShiftResponse toResponse(CashShift shift) {
        return new CashShiftResponse(
                shift.getId(),
                shift.getOpenedByUserId(),
                shift.getClosedByUserId(),
                shift.getStatus(),
                shift.getOpeningCash(),
                shift.getClosingCash(),
                shift.getOpenedAt(),
                shift.getClosedAt()
        );
    }
}
