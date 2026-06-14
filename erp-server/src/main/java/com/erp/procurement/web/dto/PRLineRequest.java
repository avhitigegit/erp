package com.erp.procurement.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record PRLineRequest(
        @NotNull UUID itemId,
        @NotNull @Positive BigDecimal quantity,
        String unitOfMeasure,
        BigDecimal estimatedUnitPrice,
        String notes
) {}
