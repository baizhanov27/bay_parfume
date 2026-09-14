package kz.bay.parfume.modules.sales.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import kz.bay.parfume.modules.sales.domain.SaleItemType;

public record SaleItemRequest(
        SaleItemType itemType,
        Long perfumeId,
        Long bottleId,
        @NotNull @Min(1) @Max(5000) Integer quantity
) {
    public SaleItemRequest(Long perfumeId, Integer quantity) {
        this(SaleItemType.PERFUME, perfumeId, null, quantity);
    }
}
