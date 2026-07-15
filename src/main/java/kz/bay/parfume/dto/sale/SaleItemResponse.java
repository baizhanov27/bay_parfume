package kz.bay.parfume.dto.sale;

import kz.bay.parfume.enums.SaleItemType;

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
        String unitLabel
) {
}
