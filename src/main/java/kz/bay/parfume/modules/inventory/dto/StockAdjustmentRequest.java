package kz.bay.parfume.modules.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockAdjustmentRequest(
        @NotNull Integer delta,
        @Size(max = 255) String reason
) {
}
