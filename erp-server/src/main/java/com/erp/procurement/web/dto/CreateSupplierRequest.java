package com.erp.procurement.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record CreateSupplierRequest(
        @NotBlank String code,
        @NotBlank String name,
        String contactPerson,
        String phone,
        String email,
        String address,
        @Pattern(regexp = "cash|credit", message = "must be 'cash' or 'credit'") String paymentTerms,
        BigDecimal creditLimit,
        Integer creditDays,
        String ratingNotes
) {}
