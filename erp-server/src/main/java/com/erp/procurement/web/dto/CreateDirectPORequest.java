package com.erp.procurement.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateDirectPORequest(
        @NotNull UUID supplierId,
        @NotNull LocalDate orderDate,
        LocalDate expectedDeliveryDate,
        @NotNull String paymentType,
        Integer creditDays,
        String notes,
        @NotEmpty @Valid List<POLineRequest> lines
) {}
