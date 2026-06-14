package com.erp.inventory.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record GrnLineDto(
        UUID id,
        UUID poLineId,
        UUID itemId,
        BigDecimal qtyReceived,
        BigDecimal unitCost,
        BigDecimal lineTotal,
        String discrepancyNote,
        int lineNumber
) {}
