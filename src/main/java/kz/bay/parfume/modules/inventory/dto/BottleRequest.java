package kz.bay.parfume.modules.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record BottleRequest(
        @NotBlank @Size(max = 160) String name,
        @NotNull @Min(1) @Max(5000) Integer volumeMl,
        @NotBlank @Size(max = 80) String sku,
        @NotNull @DecimalMin("1.00") @jakarta.validation.constraints.Digits(integer = 12, fraction = 2) BigDecimal purchasePrice,
        @NotNull @DecimalMin("1.00") @jakarta.validation.constraints.Digits(integer = 12, fraction = 2) BigDecimal salePrice,
        @NotNull @Min(0) Integer stockQuantity,
        @NotNull @Min(0) Integer minStockQuantity,
        @Size(max = 7200000) String imageDataUrl
) {
    public BottleRequest(
            String name,
            Integer volumeMl,
            String sku,
            BigDecimal purchasePrice,
            BigDecimal salePrice,
            Integer stockQuantity,
            Integer minStockQuantity
    ) {
        this(name, volumeMl, sku, purchasePrice, salePrice, stockQuantity, minStockQuantity, null);
    }
}
