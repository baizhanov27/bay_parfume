package kz.bay.parfume.modules.expenses.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ExpenseRequest(
        @NotBlank String title,
        @NotBlank String category,
        @NotNull @DecimalMin("1.00") BigDecimal amount,
        String comment
) {
}
