package com.erp.finance.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateBudgetRequest(
        @NotNull @Min(2020) int year,
        UUID categoryId,
        UUID projectSiteId,
        String notes,
        @NotEmpty @Valid List<LineRequest> lines
) {
    public record LineRequest(
            @NotNull @Min(1) @Max(12) int month,
            @NotNull BigDecimal amount
    ) {}
}
