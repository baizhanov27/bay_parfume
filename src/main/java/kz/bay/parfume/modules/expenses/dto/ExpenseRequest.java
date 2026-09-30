package kz.bay.parfume.modules.expenses.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ExpenseRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 80) String category,
        @NotNull @DecimalMin("1.00") @Digits(integer = 12, fraction = 2) BigDecimal amount,
        @Size(max = 500) String comment,
        @NotNull FundingSource fundingSource,
        @Positive Long cashShiftId
) {
    public enum FundingSource { CASH_SHIFT, EXTERNAL }
    public ExpenseRequest(String title, String category, BigDecimal amount, String comment) {
        this(title, category, amount, comment, FundingSource.EXTERNAL, null);
    }
}
