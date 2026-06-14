package com.erp.inventory.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateGrnRequest(
        UUID poId,
        @NotNull UUID supplierId,
        @NotNull UUID storeId,
        @NotNull LocalDate receivedDate,
        @NotNull String paymentType,
        String notes,
        @NotEmpty @Valid List<GrnLineRequest> lines
) {}
