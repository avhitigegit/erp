package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record VoucherSummaryDto(
        UUID id,
        String voucherNumber,
        LocalDate voucherDate,
        String payee,
        BigDecimal amount,
        String status
) {}
