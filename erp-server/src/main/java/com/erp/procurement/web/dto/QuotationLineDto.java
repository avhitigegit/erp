package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record QuotationLineDto(
        UUID id,
        UUID prLineId,
        BigDecimal unitPrice,
        String remarks
) {}
