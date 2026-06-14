package com.erp.procurement.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record QuotationDto(
        UUID id,
        UUID companyId,
        UUID requisitionId,
        UUID supplierId,
        String supplierName,
        LocalDate quoteDate,
        LocalDate validityDate,
        String paymentTerms,
        Integer creditDays,
        String notes,
        String status,
        Instant createdAt,
        List<QuotationLineDto> lines
) {}
