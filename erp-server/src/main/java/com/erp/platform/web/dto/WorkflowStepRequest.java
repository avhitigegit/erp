package com.erp.platform.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record WorkflowStepRequest(
        @NotNull @Min(1) Integer stepOrder,
        @NotBlank String label,
        UUID approverRoleId,
        UUID approverUserId,
        BigDecimal minAmount,
        BigDecimal maxAmount
) {}
