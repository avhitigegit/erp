package com.erp.inventory.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateAdjustmentRequest(
        @NotNull UUID storeId,
        @NotNull LocalDate adjustmentDate,
        @NotBlank String reasonCode,
        String reasonDetail,
        @NotEmpty @Valid List<AdjustmentLineRequest> lines
) {}
