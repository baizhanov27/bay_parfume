package kz.bay.parfume.modules.settings.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SalesSettingsUpdateRequest(
        @NotNull(message = "Укажите максимальную скидку")
        @DecimalMin(value = "0.00", message = "Максимальная скидка не может быть отрицательной")
        @DecimalMax(value = "100.00", message = "Максимальная скидка не может быть больше 100%")
        @jakarta.validation.constraints.Digits(integer = 3, fraction = 2) BigDecimal maxSaleDiscountPercent
) {
}
