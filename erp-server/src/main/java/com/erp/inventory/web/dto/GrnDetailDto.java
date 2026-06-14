package com.erp.inventory.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record GrnDetailDto(
        UUID id,
        UUID companyId,
        String grnNumber,
        UUID poId,
        UUID supplierId,
        UUID storeId,
        LocalDate receivedDate,
        String paymentType,
        String status,
        String notes,
        Instant createdAt,
        Instant updatedAt,
        List<GrnLineDto> lines
) {}
