package com.erp.procurement.web.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record FromQuotationPORequest(
        @NotNull UUID requisitionId,
        LocalDate expectedDeliveryDate,
        String notes
) {}
