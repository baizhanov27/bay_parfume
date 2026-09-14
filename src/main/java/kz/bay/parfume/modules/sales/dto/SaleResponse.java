package kz.bay.parfume.modules.sales.dto;

import kz.bay.parfume.modules.sales.domain.PaymentMethod;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record SaleResponse(
        Long id,
        Long shiftId,
        Integer shiftDailyNumber,
        Long traderId,
        String traderFullName,
        PaymentMethod paymentMethod,
        BigDecimal cashAmount,
        BigDecimal nonCashAmount,
        BigDecimal grossAmount,
        BigDecimal discountPercent,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        OffsetDateTime createdAt,
        List<SaleItemResponse> items
) {
}
