package kz.bay.parfume.dto.report;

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
