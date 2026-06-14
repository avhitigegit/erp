package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SupplierListItemDto(
        UUID id,
        String code,
        String name,
        String contactPerson,
        String phone,
        String email,
        String paymentTerms,
        BigDecimal outstandingBalance,
        String status
) {}
