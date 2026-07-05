package kz.bay.parfume.dto.expense;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ExpenseResponse(
        Long id,
        String title,
        String category,
        BigDecimal amount,
        String comment,
        Long createdByUserId,
        Long cashShiftId,
        OffsetDateTime createdAt
) {
}
