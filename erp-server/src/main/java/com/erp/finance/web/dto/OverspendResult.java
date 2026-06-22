package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OverspendResult(
        UUID categoryId,
        int year,
        int month,
        BigDecimal budgeted,
        BigDecimal actual,
        BigDecimal variance,
        boolean overspent
) {}
