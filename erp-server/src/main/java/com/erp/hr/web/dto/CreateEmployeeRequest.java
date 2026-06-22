package com.erp.hr.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateEmployeeRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        String nicNumber,
        @NotBlank String type,
        String designation,
        String department,
        UUID projectSiteId,
        @NotNull LocalDate joinDate,
        LocalDate endDate,
        String bankName,
        String branch,
        String accountNumber,
        BigDecimal basicSalary,
        BigDecimal dailyRate,
        String epfNumber,
        String phone,
        String email,
        String emergencyContactName,
        String emergencyContactPhone
) {}
