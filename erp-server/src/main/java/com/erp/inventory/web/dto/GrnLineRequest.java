package com.erp.inventory.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record GrnLineRequest(
        UUID poLineId,
        @NotNull UUID itemId,
        @NotNull @Positive BigDecimal qtyReceived,
        @NotNull @Positive BigDecimal unitCost,
        String discrepancyNote
) {}
