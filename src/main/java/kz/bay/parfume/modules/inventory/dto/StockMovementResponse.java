package kz.bay.parfume.modules.inventory.dto;

import java.time.OffsetDateTime;

public record StockMovementResponse(
        Long id,
        Long perfumeId,
        Integer delta,
        String reason,
        String sourceType,
        Long sourceId,
        Long createdByUserId,
        OffsetDateTime createdAt
) {
}
