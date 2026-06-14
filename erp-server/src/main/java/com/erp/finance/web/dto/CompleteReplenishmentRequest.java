package com.erp.finance.web.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record CompleteReplenishmentRequest(
        @NotBlank String paidFrom,
        UUID bankAccountId
) {}
