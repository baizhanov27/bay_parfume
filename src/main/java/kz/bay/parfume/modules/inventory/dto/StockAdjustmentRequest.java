package kz.bay.parfume.modules.inventory.dto;
import jakarta.validation.constraints.*;
public record StockAdjustmentRequest(
        @NotNull @DecimalMin("0") @Digits(integer=10, fraction=2) java.math.BigDecimal quantity,
        @NotBlank String operation,
        @Min(0) Long expectedVersion,
        @Size(max = 255) String reason
) {
    public StockAdjustmentRequest(int quantity, String operation, Long expectedVersion, String reason) {
        this(java.math.BigDecimal.valueOf(quantity), operation, expectedVersion, reason);
    }
}
