package kz.bay.parfume.modules.cash.dto;

import java.math.BigDecimal;

public record ShiftBalanceResponse(Long shiftId, BigDecimal openingAmount,
                                   BigDecimal sales, BigDecimal expenses, BigDecimal balance) {}
