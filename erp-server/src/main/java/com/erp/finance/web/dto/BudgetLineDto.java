package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record BudgetLineDto(
        UUID id,
        int month,
        BigDecimal amount
) {}
