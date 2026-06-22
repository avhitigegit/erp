package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record EmployeeDto(
        UUID id,
        UUID companyId,
        String empNumber,
        String firstName,
        String lastName,
        String fullName,
        String nicNumber,
        String type,
        String designation,
        String department,
        UUID projectSiteId,
        LocalDate joinDate,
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
        String emergencyContactPhone,
        String status,
        Instant createdAt
) {}
