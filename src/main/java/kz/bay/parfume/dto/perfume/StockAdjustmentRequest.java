package kz.bay.parfume.dto.perfume;

import jakarta.validation.constraints.NotNull;

public record StockAdjustmentRequest(
        @NotNull Integer delta,
        String reason
) {
}
