package com.erp.finance.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentAllocationRequest(
        @NotNull UUID payableId,
        @NotNull @DecimalMin("0.01") BigDecimal allocatedAmount
) {}
