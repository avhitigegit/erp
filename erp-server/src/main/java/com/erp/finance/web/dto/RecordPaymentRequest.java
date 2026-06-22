package com.erp.finance.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record RecordPaymentRequest(
        @NotNull UUID supplierId,
        @NotNull LocalDate paymentDate,
        @NotBlank String paymentMethod,
        UUID bankAccountId,
        @NotNull @DecimalMin("0.01") BigDecimal totalAmount,
        String reference,
        String notes,
        @NotEmpty @Valid List<PaymentAllocationRequest> allocations
) {}
