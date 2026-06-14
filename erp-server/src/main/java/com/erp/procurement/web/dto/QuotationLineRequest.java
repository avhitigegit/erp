package com.erp.procurement.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record QuotationLineRequest(
        @NotNull UUID prLineId,
        @NotNull @Positive BigDecimal unitPrice,
        String remarks
) {}
