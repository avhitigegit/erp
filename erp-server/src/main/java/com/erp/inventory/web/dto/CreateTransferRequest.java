package com.erp.inventory.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateTransferRequest(
        @NotNull UUID fromStoreId,
        @NotNull UUID toStoreId,
        @NotNull LocalDate transferDate,
        String notes,
        @NotEmpty @Valid List<TransferLineRequest> lines
) {}
