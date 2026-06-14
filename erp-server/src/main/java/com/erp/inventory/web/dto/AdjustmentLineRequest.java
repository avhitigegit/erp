package com.erp.inventory.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record AdjustmentLineRequest(
        @NotNull UUID itemId,
        @NotNull BigDecimal qtyChange,
        @NotNull @DecimalMin("0.00") BigDecimal unitCost
) {}
