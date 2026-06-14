package com.erp.inventory.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record IssueNoteLineDto(
        UUID id,
        UUID itemId,
        BigDecimal quantity,
        BigDecimal unitCost,
        BigDecimal lineTotal,
        int lineNumber
) {}
