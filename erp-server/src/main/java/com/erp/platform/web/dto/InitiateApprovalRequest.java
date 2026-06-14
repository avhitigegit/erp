package com.erp.platform.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record InitiateApprovalRequest(
        @NotBlank String documentType,
        @NotNull  UUID   documentId,
        String documentNumber,
        BigDecimal amount,
        @NotNull UUID requestedByUserId
) {}
