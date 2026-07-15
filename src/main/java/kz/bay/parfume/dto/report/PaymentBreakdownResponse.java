package kz.bay.parfume.dto.report;

import java.math.BigDecimal;

public record PaymentBreakdownResponse(
        String paymentMethod,
        String title,
        BigDecimal amount,
        Long salesCount
) {
}
