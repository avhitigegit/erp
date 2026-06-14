package com.erp.inventory.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AdjustmentLineDto(
        UUID id,
        UUID itemId,
        BigDecimal qtyChange,
        BigDecimal unitCost,
        BigDecimal currentBalance,
        int lineNumber
) {}
