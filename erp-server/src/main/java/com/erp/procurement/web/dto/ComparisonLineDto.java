package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ComparisonLineDto(
        UUID prLineId,
        UUID itemId,
        String itemName,
        String uom,
        BigDecimal requiredQty,
        List<ComparisonQuotationDto> quotations
) {}
