package com.erp.inventory.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AdjustmentDetailDto(
        UUID id,
        UUID companyId,
        String adjustmentNumber,
        UUID storeId,
        LocalDate adjustmentDate,
        String reasonCode,
        String reasonDetail,
        String status,
        UUID approvalInstanceId,
        Instant createdAt,
        List<AdjustmentLineDto> lines
) {}
