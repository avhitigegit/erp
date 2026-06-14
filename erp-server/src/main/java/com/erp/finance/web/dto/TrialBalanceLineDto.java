package com.erp.finance.web.dto;

import java.math.BigDecimal;

public record TrialBalanceLineDto(
        String code,
        String name,
        String accountType,
        BigDecimal totalDebit,
        BigDecimal totalCredit,
        BigDecimal netBalance
) {}
