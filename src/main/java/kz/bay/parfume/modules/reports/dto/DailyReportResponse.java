package kz.bay.parfume.modules.reports.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyReportResponse(
        LocalDate date,
        Long salesCount,
        BigDecimal revenue,
        BigDecimal costOfGoods,
        BigDecimal expenses,
        BigDecimal grossProfit,
        BigDecimal profit,
        Integer soldItems
) {
}
