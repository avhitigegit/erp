package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PRLineDetailDto(
        UUID id,
        UUID itemId,
        BigDecimal quantity,
        String unitOfMeasure,
        BigDecimal estimatedUnitPrice,
        String notes,
        int lineNumber
) {}
