package com.erp.procurement.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record POLineRequest(
        @NotNull UUID itemId,
        @NotNull @Positive BigDecimal quantityOrdered,
        @NotNull @Positive BigDecimal unitPrice,
        String unitOfMeasure
) {}
