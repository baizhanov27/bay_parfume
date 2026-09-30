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
        @jakarta.validation.constraints.Digits(integer = 12, fraction = 2) BigDecimal discountAmount,
        @Deprecated
        @DecimalMin(value = "0.00", message = "Скидка не может быть отрицательной")
        @DecimalMax(value = "100.00", message = "Скидка не может быть больше 100%")
        @jakarta.validation.constraints.Digits(integer = 3, fraction = 2) BigDecimal discountPercent,
        @DecimalMin(value = "0.00", message = "Наличная часть не может быть отрицательной")
        @jakarta.validation.constraints.Digits(integer = 12, fraction = 2) BigDecimal cashAmount,
        @DecimalMin(value = "0.00", message = "Безналичная часть не может быть отрицательной")
        @jakarta.validation.constraints.Digits(integer = 12, fraction = 2) BigDecimal nonCashAmount,
        @NotEmpty @jakarta.validation.constraints.Size(max = 100) List<@NotNull @Valid SaleItemRequest> items,
        @NotNull @DecimalMin("0.00") @jakarta.validation.constraints.Digits(integer = 12, fraction = 2) BigDecimal expectedTotal
) {
    public SaleRequest(Long shiftId, PaymentMethod paymentMethod, BigDecimal discountAmount,
                       BigDecimal discountPercent, BigDecimal cashAmount, BigDecimal nonCashAmount,
                       List<SaleItemRequest> items) {
        this(shiftId, paymentMethod, discountAmount, discountPercent, cashAmount, nonCashAmount, items, null);
    }

    public SaleRequest(
            Long shiftId,
            PaymentMethod paymentMethod,
            BigDecimal discountAmount,
            BigDecimal discountPercent,
            List<SaleItemRequest> items
    ) {
        this(shiftId, paymentMethod, discountAmount, discountPercent, null, null, items, null);
    }
}
