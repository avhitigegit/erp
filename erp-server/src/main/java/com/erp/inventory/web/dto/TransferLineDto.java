package com.erp.inventory.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferLineDto(
        UUID id,
        UUID itemId,
        BigDecimal quantity,
        BigDecimal unitCost,
        int lineNumber
) {}
