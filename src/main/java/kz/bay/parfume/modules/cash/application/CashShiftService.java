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
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.cash.persistence.CashShiftRepository;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.shared.security.AuthenticatedUser;
import kz.bay.parfume.shared.security.SecurityUtils;
import kz.bay.parfume.shared.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class CashShiftService {

    @org.springframework.beans.factory.annotation.Value("${app.business-time-zone:Asia/Bishkek}")
    private String businessTimeZone = "Asia/Bishkek";

    private final CashShiftRepository cashShiftRepository;
    private final NotificationGateway notifications;
    private final AuditLogService auditLogService;
    private final ReportService reportService;
    private final UserRepository userRepository;

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public kz.bay.parfume.modules.cash.dto.ShiftBalanceResponse getBalance(Long shiftId) {
        AuthenticatedUser actor = SecurityUtils.requireCurrentUser();
        CashShift shift = cashShiftRepository.findById(shiftId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Кассовая смена не найдена"));
        if (actor.role() != Role.ADMIN && !actor.id().equals(shift.getOpenedByUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Можно просматривать только свою кассовую смену");
        }
        CashShiftReportResponse report = reportService.getCashShiftReport(shiftId);
        return new kz.bay.parfume.modules.cash.dto.ShiftBalanceResponse(shiftId,
                report.openingCash(), report.revenue(), report.expenses(), report.expectedCash());
    }

    @Transactional(readOnly = true)
    public CashShiftResponse getCurrentShift() {
        AuthenticatedUser actor = SecurityUtils.requireCurrentUser();
        if (actor.role() == Role.ADMIN) {
            return cashShiftRepository.findFirstByStatusOrderByOpenedAtDesc(CashShiftStatus.OPEN)
                    .or(() -> cashShiftRepository.findFirstByOrderByOpenedAtDesc())
                    .map(this::toResponse)
                    .orElse(null);
        }
        return cashShiftRepository.findFirstByOpenedByUserIdAndStatusOrderByOpenedAtDesc(actor.id(), CashShiftStatus.OPEN)
                .or(() -> cashShiftRepository.findFirstByOpenedByUserIdOrderByOpenedAtDesc(actor.id()))
                .map(this::toResponse)
                .orElse(null);
    }

    @Transactional
    public CashShiftResponse open(OpenShiftRequest request) {
        if (request.openingCash().compareTo(BigDecimal.ZERO) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Начальная сумма не может быть отрицательной");
        }
        Long actorId = SecurityUtils.requireCurrentUserId();
        if (cashShiftRepository.existsByStatus(CashShiftStatus.OPEN)) {
            throw new ApiException(HttpStatus.CONFLICT, "Касса уже открыта. Сначала закройте текущую смену, затем открывайте новую.");
        }

        OffsetDateTime openedAt = OffsetDateTime.now(ZoneId.of(businessTimeZone));
        CashShift shift = new CashShift();
        shift.setOpenedByUserId(actorId);
        shift.setBusinessDate(openedAt.atZoneSameInstant(ZoneId.of(businessTimeZone)).toLocalDate());
        shift.setDailyShiftNumber(nextDailyShiftNumber(openedAt));
        shift.setStatus(CashShiftStatus.OPEN);
        shift.setOpeningCash(MoneyUtils.tenge(request.openingCash()));
        shift.setOpenedAt(openedAt);
        try {
            CashShift saved = cashShiftRepository.saveAndFlush(shift);
            auditLogService.log(actorId, "CASH_SHIFT_OPENED", "CASH_SHIFT", saved.getId(), "openingCash=" + saved.getOpeningCash());
            notifications.notifyAdmins("Касса открыта. " + shiftLabel(saved)
                    + ", продавец: " + userDisplayName(actorId)
                    + ", начальная сумма: " + saved.getOpeningCash() + " сом");
            return toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Касса уже открыта. Обновите страницу и закройте текущую смену перед открытием новой.");
        }
    }

    @Transactional
    public CashShiftResponse close(Long shiftId, CloseShiftRequest request) {
        if (request.closingCash().compareTo(BigDecimal.ZERO) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Итоговая сумма не может быть отрицательной");
        }
        CashShift shift = cashShiftRepository.findByIdForUpdate(shiftId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Кассовая смена не найдена"));
        if (shift.getStatus() == CashShiftStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "Кассовая смена уже закрыта. Обновите страницу.");
        }

        Long actorId = SecurityUtils.requireCurrentUserId();
        boolean traderClosingForeignShift = SecurityUtils.currentUser()
                .filter(user -> user.role() == Role.TRADER)
                .map(user -> !user.id().equals(shift.getOpenedByUserId()))
                .orElse(false);
        if (traderClosingForeignShift) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Эту кассовую смену может закрыть только продавец, который её открыл, или ADMIN");
        }

        shift.setClosedByUserId(actorId);
        shift.setClosingCash(MoneyUtils.tenge(request.closingCash()));
        shift.setClosedAt(OffsetDateTime.now());
        shift.setStatus(CashShiftStatus.CLOSED);
        CashShift saved = cashShiftRepository.save(shift);

        CashShiftReportResponse report = reportService.getCashShiftReport(saved.getId());
        auditLogService.log(actorId, "CASH_SHIFT_CLOSED", "CASH_SHIFT", saved.getId(), "closingCash=" + saved.getClosingCash() + "; expectedCash=" + report.expectedCash() + "; difference=" + report.difference() + "; comment=" + request.comment());
        notifications.notifyAdmins("Касса закрыта. " + shiftLabel(saved)
                + ", продавец: " + userDisplayName(saved.getOpenedByUserId())
                + "\nНачальная сумма: " + MoneyUtils.tenge(saved.getOpeningCash()) + " сом"
                + "\nПродажи (наличные, карта, перевод, смешанные): " + MoneyUtils.tenge(report.revenue()) + " сом"
                + "\nРасходы из кассы этой смены: " + MoneyUtils.tenge(report.expenses()) + " сом"
                + "\nОжидаемый общий остаток (все оплаты): "
                + MoneyUtils.tenge(report.expectedCash()) + " сом"
                + "\nФактическая общая сумма: " + saved.getClosingCash() + " сом"
                + "\nРасхождение (ожидается − факт): " + MoneyUtils.tenge(report.difference()) + " сом");
        return toResponse(saved);
    }

    private int nextDailyShiftNumber(OffsetDateTime openedAt) {
        return cashShiftRepository.findMaxDailyShiftNumber(openedAt.atZoneSameInstant(ZoneId.of(businessTimeZone)).toLocalDate()) + 1;
    }

    private String shiftLabel(CashShift shift) {
        Integer dailyNumber = shift.getDailyShiftNumber();
        return "Смена №" + (dailyNumber == null ? shift.getId() : dailyNumber);
    }

    private String userDisplayName(Long userId) {
        if (userId == null) {
            return "system";
        }
        return userRepository.findById(userId)
                .map(user -> user.getFullName() == null || user.getFullName().isBlank() ? "#" + userId : user.getFullName())
                .orElse("#" + userId);
    }

    private CashShiftResponse toResponse(CashShift shift) {
        return new CashShiftResponse(
                shift.getId(),
                shift.getDailyShiftNumber(),
                shift.getOpenedByUserId(),
                userDisplayName(shift.getOpenedByUserId()),
                shift.getClosedByUserId(),
                shift.getStatus(),
                shift.getOpeningCash(),
                shift.getClosingCash(),
                shift.getOpenedAt(),
                shift.getClosedAt()
        );
    }
}
