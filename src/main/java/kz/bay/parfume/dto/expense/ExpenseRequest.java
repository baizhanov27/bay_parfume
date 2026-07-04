package kz.bay.parfume.dto.expense;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ExpenseRequest(
        @NotBlank String title,
        @NotBlank String category,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        String comment,
        Long createdByUserId
) {
}
