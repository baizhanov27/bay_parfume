package kz.bay.parfume.dto.perfume;

import kz.bay.parfume.enums.PerfumeStatus;

import java.math.BigDecimal;

public record PerfumeResponse(
        Long id,
        String brand,
        String name,
        Integer volumeMl,
        String sku,
        BigDecimal purchasePrice,
        BigDecimal salePrice,
        Integer stockQuantity,
        Integer minStockQuantity,
        Integer maxSaleVolumeMl,
        PerfumeStatus status,
        String imageDataUrl
) {
}
