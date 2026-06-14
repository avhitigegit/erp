package com.erp.procurement.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SelectQuotationRequest(
        @NotNull UUID selectedQuotationId,
        String justification
) {}
