package com.erp.hr.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreatePayrollRunRequest(
        @NotNull @Min(2020) int periodYear,
        @NotNull @Min(1) @Max(12) int periodMonth,
        @NotBlank String runType
) {}
