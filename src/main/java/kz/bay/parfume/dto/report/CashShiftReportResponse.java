package kz.bay.parfume.dto.report;

import kz.bay.parfume.enums.CashShiftStatus;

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
