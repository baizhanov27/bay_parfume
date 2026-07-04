package kz.bay.parfume.dto.perfume;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PerfumeRequest(
        @NotBlank String brand,
        @NotBlank String name,
        @NotNull @Min(1) Integer volumeMl,
        @NotBlank String sku,
        @NotNull @DecimalMin("0.00") BigDecimal purchasePrice,
        @NotNull @DecimalMin("0.00") BigDecimal salePrice,
        @NotNull @Min(0) Integer stockQuantity,
        @NotNull @Min(0) Integer minStockQuantity
) {
}
