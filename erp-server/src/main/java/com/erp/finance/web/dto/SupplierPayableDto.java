package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record SupplierPayableDto(
        UUID id,
        UUID companyId,
        UUID supplierId,
        String sourceType,
        UUID sourceId,
        String sourceNumber,
        BigDecimal originalAmount,
        BigDecimal outstandingBalance,
        LocalDate dueDate,
        String status,
        long daysOverdue,
        Instant createdAt
) {}
