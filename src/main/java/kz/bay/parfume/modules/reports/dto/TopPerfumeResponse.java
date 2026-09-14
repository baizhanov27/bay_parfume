package kz.bay.parfume.modules.reports.dto;

import java.math.BigDecimal;

public record TopPerfumeResponse(
        Long perfumeId,
        String brand,
        String name,
        String sku,
        Integer soldItems,
        BigDecimal revenue
) {
}
