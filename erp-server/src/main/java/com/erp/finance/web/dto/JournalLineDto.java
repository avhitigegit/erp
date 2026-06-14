package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record JournalLineDto(
        UUID id,
        UUID accountId,
        BigDecimal debit,
        BigDecimal credit,
        UUID projectSiteId,
        UUID supplierId,
        UUID employeeId,
        String description,
        int lineNumber
) {}
