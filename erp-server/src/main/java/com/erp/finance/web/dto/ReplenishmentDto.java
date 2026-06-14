package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReplenishmentDto(
        UUID id,
        UUID companyId,
        UUID floatId,
        BigDecimal amount,
        Instant requestedAt,
        String paidFrom,
        UUID bankAccountId,
        String status,
        Instant completedAt,
        UUID completedBy
) {}
