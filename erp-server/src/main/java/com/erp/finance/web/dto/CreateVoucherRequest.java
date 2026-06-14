package com.erp.finance.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateVoucherRequest(
        @NotNull LocalDate voucherDate,
        @NotBlank String payee,
        UUID categoryId,
        UUID projectSiteId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank String description,
        UUID receiptAttachmentId
) {}
