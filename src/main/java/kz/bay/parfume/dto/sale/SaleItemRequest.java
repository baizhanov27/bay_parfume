package kz.bay.parfume.dto.sale;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SaleItemRequest(
        @NotNull Long perfumeId,
        @Min(1) Integer quantity
) {
}
