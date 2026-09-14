package kz.bay.parfume.modules.reports.dto;

import java.math.BigDecimal;

public record PaymentBreakdownResponse(
        String paymentMethod,
        String title,
        BigDecimal amount,
        Long salesCount
) {
}
