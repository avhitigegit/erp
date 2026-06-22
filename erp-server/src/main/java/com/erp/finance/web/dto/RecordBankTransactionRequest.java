package com.erp.finance.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RecordBankTransactionRequest(
        @NotNull LocalDate transactionDate,
        @NotBlank String type,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        String description,
        String sourceType,
        UUID sourceId,
        String statementReference
) {}
