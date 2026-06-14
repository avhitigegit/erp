package com.erp.finance.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateFloatRequest(
        @NotNull UUID custodianUserId,
        @NotBlank String custodianName,
        @NotNull @DecimalMin("1.00") BigDecimal floatLimit
) {}
