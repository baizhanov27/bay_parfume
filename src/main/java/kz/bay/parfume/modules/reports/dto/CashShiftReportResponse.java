package kz.bay.parfume.modules.reports.dto;

import kz.bay.parfume.modules.cash.domain.CashShiftStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CashShiftReportResponse(
        Long shiftId,
        CashShiftStatus status,
        Long openedByUserId,
        Long closedByUserId,
        OffsetDateTime openedAt,
        OffsetDateTime closedAt,
        Long salesCount,
        Integer soldItems,
        Integer soldBottles,
        BigDecimal openingCash,
        BigDecimal cashSales,
        BigDecimal revenue,
        BigDecimal costOfGoods,
        BigDecimal expenses,
        BigDecimal grossProfit,
        BigDecimal profit,
        BigDecimal expectedCash,
        BigDecimal closingCash,
        BigDecimal difference
) {
}
