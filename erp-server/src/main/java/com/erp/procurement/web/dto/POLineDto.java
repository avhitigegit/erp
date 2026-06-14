package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record POLineDto(
        UUID id,
        UUID prLineId,
        UUID itemId,
        BigDecimal quantityOrdered,
        BigDecimal quantityReceived,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        String unitOfMeasure,
        int lineNumber
) {}
