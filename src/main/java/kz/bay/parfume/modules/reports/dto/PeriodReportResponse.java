package kz.bay.parfume.modules.reports.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PeriodReportResponse(
        LocalDate from,
        LocalDate to,
        Long salesCount,
        Integer soldItems,
        BigDecimal revenue,
        BigDecimal discountAmount,
        BigDecimal costOfGoods,
        BigDecimal expenses,
        BigDecimal grossProfit,
        BigDecimal profit,
        BigDecimal averageReceipt,
        List<PaymentBreakdownResponse> payments,
        List<TopPerfumeResponse> topPerfumes,
        List<PeriodBreakdownResponse> dailyBreakdown
) {
}
