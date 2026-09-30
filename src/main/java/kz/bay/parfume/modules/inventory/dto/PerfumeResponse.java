package kz.bay.parfume.modules.inventory.dto;

import kz.bay.parfume.modules.inventory.domain.PerfumeStatus;

import java.math.BigDecimal;

public record PerfumeResponse(
        Long id,
        String brand,
        String name,
        Integer volumeMl,
        String sku,
        BigDecimal purchasePrice,
        BigDecimal salePrice,
        BigDecimal stockQuantity,
        Integer minStockQuantity,
        Integer maxSaleVolumeMl,
        PerfumeStatus status,
        String imageDataUrl,
        long version
) {
}
