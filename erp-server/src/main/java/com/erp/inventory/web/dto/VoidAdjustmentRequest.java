package com.erp.inventory.web.dto;

import jakarta.validation.constraints.NotBlank;

public record VoidAdjustmentRequest(@NotBlank String reason) {}
