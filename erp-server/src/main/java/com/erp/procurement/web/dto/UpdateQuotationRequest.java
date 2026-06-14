package com.erp.procurement.web.dto;

import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;

public record UpdateQuotationRequest(
        LocalDate quoteDate,
        LocalDate validityDate,
        String paymentTerms,
        Integer creditDays,
        String notes,
        @Valid List<QuotationLineRequest> lines
) {}
