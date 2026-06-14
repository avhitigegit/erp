package com.erp.procurement.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateQuotationRequest(
        @NotNull UUID supplierId,
        @NotNull LocalDate quoteDate,
        LocalDate validityDate,
        @NotNull String paymentTerms,
        Integer creditDays,
        String notes,
        @NotEmpty @Valid List<QuotationLineRequest> lines
) {}
