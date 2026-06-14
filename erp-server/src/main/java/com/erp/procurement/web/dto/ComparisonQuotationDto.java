package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ComparisonQuotationDto(
        UUID quotationId,
        UUID supplierId,
        String supplierName,
        BigDecimal unitPrice,
        boolean isLowest,
        String paymentTerms,
        Integer creditDays
) {}
