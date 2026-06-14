package com.erp.inventory.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record GrnSummaryDto(
        UUID id,
        String grnNumber,
        UUID poId,
        UUID supplierId,
        UUID storeId,
        LocalDate receivedDate,
        String status,
        Instant createdAt
) {}
