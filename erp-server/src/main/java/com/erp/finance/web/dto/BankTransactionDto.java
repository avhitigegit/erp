package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record BankTransactionDto(
        UUID id,
        UUID bankAccountId,
        LocalDate transactionDate,
        String type,
        BigDecimal amount,
        String description,
        String sourceType,
        UUID sourceId,
        boolean reconciled,
        String statementReference,
        Instant createdAt
) {}
