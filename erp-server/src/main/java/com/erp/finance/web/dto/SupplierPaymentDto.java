package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record SupplierPaymentDto(
        UUID id,
        UUID companyId,
        String paymentNumber,
        UUID supplierId,
        LocalDate paymentDate,
        String paymentMethod,
        UUID bankAccountId,
        BigDecimal totalAmount,
        String reference,
        String notes,
        UUID journalEntryId,
        List<AllocationDto> allocations,
        Instant createdAt
) {
    public record AllocationDto(UUID payableId, String sourceNumber, BigDecimal allocatedAmount) {}
}
