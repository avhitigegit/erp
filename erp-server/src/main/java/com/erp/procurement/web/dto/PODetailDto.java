package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PODetailDto(
        UUID id,
        UUID companyId,
        String poNumber,
        UUID supplierId,
        String supplierName,
        UUID requisitionId,
        UUID quotationId,
        String paymentType,
        Integer creditDays,
        LocalDate orderDate,
        LocalDate expectedDeliveryDate,
        BigDecimal totalAmount,
        boolean isDirectPurchase,
        String status,
        String notes,
        Instant createdAt,
        Instant updatedAt,
        List<POLineDto> lines
) {}
