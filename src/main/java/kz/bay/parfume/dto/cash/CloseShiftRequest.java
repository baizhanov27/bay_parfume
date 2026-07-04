package kz.bay.parfume.dto.cash;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CloseShiftRequest(
        Long closedByUserId,
        @NotNull @DecimalMin("0.00") BigDecimal closingCash,
        String comment
) {
}
