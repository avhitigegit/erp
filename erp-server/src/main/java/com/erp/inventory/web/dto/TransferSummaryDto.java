package com.erp.inventory.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TransferSummaryDto(
        UUID id,
        String transferNumber,
        UUID fromStoreId,
        UUID toStoreId,
        LocalDate transferDate,
        String status,
        Instant createdAt
) {}
