package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record SupplierDto(
        UUID id,
        UUID companyId,
        String code,
        String name,
        String contactPerson,
        String phone,
        String email,
        String address,
        String paymentTerms,
        BigDecimal creditLimit,
        Integer creditDays,
        BigDecimal outstandingBalance,
        String ratingNotes,
        String status,
        Instant createdAt,
        Instant updatedAt
) {}
