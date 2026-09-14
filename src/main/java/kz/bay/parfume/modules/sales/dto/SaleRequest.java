package kz.bay.parfume.modules.sales.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import kz.bay.parfume.modules.sales.domain.PaymentMethod;

import java.math.BigDecimal;
import java.util.List;

public record SaleRequest(
        @NotNull Long shiftId,
        @NotNull PaymentMethod paymentMethod,
        @DecimalMin(value = "0.00", message = "Скидка не может быть отрицательной")
        BigDecimal discountAmount,
        @Deprecated
        @DecimalMin(value = "0.00", message = "Скидка не может быть отрицательной")
        @DecimalMax(value = "100.00", message = "Скидка не может быть больше 100%")
        BigDecimal discountPercent,
        @DecimalMin(value = "0.00", message = "Наличная часть не может быть отрицательной")
        BigDecimal cashAmount,
        @DecimalMin(value = "0.00", message = "Безналичная часть не может быть отрицательной")
        BigDecimal nonCashAmount,
        @Valid @NotEmpty List<SaleItemRequest> items
) {
    public SaleRequest(
            Long shiftId,
            PaymentMethod paymentMethod,
            BigDecimal discountAmount,
            BigDecimal discountPercent,
            List<SaleItemRequest> items
    ) {
        this(shiftId, paymentMethod, discountAmount, discountPercent, null, null, items);
    }
}
