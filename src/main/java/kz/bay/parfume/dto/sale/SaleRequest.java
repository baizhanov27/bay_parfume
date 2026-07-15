package kz.bay.parfume.dto.sale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import kz.bay.parfume.enums.PaymentMethod;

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
        @Valid @NotEmpty List<SaleItemRequest> items
) {
}
