package kz.bay.parfume.dto.settings;

import java.math.BigDecimal;

public record SalesSettingsResponse(
        BigDecimal maxSaleDiscountPercent
) {
}
