package kz.bay.parfume.dto.cash;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record OpenShiftRequest(
        Long openedByUserId,
        @NotNull @DecimalMin("0.00") BigDecimal openingCash
) {
}
