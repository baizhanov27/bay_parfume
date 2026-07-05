package kz.bay.parfume.dto.sale;

import kz.bay.parfume.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record SaleResponse(
        Long id,
        Long shiftId,
        Long traderId,
        PaymentMethod paymentMethod,
        BigDecimal totalAmount,
        OffsetDateTime createdAt,
        List<SaleItemResponse> items
) {
}
