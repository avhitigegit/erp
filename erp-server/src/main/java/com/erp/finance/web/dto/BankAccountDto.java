package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record BankAccountDto(
        UUID id,
        UUID companyId,
        String accountName,
        String accountNumber,
        String bankName,
        BigDecimal currentBalance,
        boolean active,
        long unreconciledCount
) {}
