package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record POSummaryDto(
        UUID id,
        String poNumber,
        UUID supplierId,
        String supplierName,
        BigDecimal totalAmount,
        String status,
        boolean isDirectPurchase,
        LocalDate orderDate,
        Instant createdAt
) {}
