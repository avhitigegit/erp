package com.erp.inventory.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AdjustmentSummaryDto(
        UUID id,
        String adjustmentNumber,
        UUID storeId,
        String reasonCode,
        String status,
        LocalDate adjustmentDate,
        Instant createdAt
) {}
