package kz.bay.parfume.modules.inventory.dto;

import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;

import java.math.BigDecimal;

public record BottleResponse(
        Long id,
        String name,
        Integer volumeMl,
        String sku,
        BigDecimal purchasePrice,
        BigDecimal salePrice,
        Integer stockQuantity,
        Integer minStockQuantity,
        PerfumeStatus status,
        String imageDataUrl,
        long version
) {
}
