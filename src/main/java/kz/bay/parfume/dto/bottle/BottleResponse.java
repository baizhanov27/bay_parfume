package kz.bay.parfume.dto.bottle;

import kz.bay.parfume.enums.PerfumeStatus;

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
        String imageDataUrl
) {
}
