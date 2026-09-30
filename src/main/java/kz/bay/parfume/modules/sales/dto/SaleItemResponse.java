package kz.bay.parfume.modules.sales.dto;

import kz.bay.parfume.modules.sales.domain.SaleItemType;

import java.math.BigDecimal;

public record SaleItemResponse(
        Long id,
        Long perfumeId,
        String brand,
        String name,
        String sku,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal purchasePriceAtSale,
        BigDecimal lineTotal,
        SaleItemType itemType,
        Long bottleId,
        String unitLabel,
        BigDecimal oilMl,
        BigDecimal waterMl
) {
}
