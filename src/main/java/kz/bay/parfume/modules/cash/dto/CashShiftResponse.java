package kz.bay.parfume.modules.cash.dto;

import kz.bay.parfume.modules.cash.domain.CashShiftStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CashShiftResponse(
        Long id,
        Integer dailyShiftNumber,
        Long openedByUserId,
        String openedByFullName,
        Long closedByUserId,
        CashShiftStatus status,
        BigDecimal openingCash,
        BigDecimal closingCash,
        OffsetDateTime openedAt,
        OffsetDateTime closedAt
) {
}
