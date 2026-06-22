package com.erp.finance.web.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record CreateBankAccountRequest(
        @NotBlank String accountName,
        String accountNumber,
        String bankName,
        BigDecimal openingBalance
) {}
