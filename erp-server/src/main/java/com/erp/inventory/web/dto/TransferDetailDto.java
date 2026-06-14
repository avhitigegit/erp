package com.erp.inventory.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record TransferDetailDto(
        UUID id,
        UUID companyId,
        String transferNumber,
        UUID fromStoreId,
        UUID toStoreId,
        LocalDate transferDate,
        String status,
        String notes,
        Instant createdAt,
        List<TransferLineDto> lines
) {}
