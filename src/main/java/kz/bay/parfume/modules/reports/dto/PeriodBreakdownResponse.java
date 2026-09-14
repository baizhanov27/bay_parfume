package kz.bay.parfume.modules.reports.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PeriodBreakdownResponse(
        LocalDate date,
        Long salesCount,
        BigDecimal revenue,
        BigDecimal expenses,
        BigDecimal profit,
        Integer soldItems
) {
}
