package kz.bay.parfume.modules.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BottleStockAdjustmentRequest(
        @NotNull @Min(1) Integer quantity,
        @NotBlank @Size(max = 120) String operation
) {
}
