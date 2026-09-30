package kz.bay.parfume.modules.inventory.dto;
import jakarta.validation.constraints.*;
public record BottleStockAdjustmentRequest(
        @NotNull @Min(0) Integer quantity,
        @NotBlank @Size(max = 120) String operation,
        @Min(0) Long expectedVersion
) {}
