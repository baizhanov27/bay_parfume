package kz.bay.parfume.dto.sale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import kz.bay.parfume.enums.PaymentMethod;

import java.util.List;

public record SaleRequest(
        @NotNull Long shiftId,
        Long traderId,
        @NotNull PaymentMethod paymentMethod,
        @Valid @NotEmpty List<SaleItemRequest> items
) {
}
