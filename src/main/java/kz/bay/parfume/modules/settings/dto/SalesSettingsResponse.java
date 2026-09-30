package kz.bay.parfume.modules.settings.dto;

import java.math.BigDecimal;

public record SalesSettingsResponse(
        BigDecimal maxSaleDiscountPercent,
        String businessTimeZone
) {
}
