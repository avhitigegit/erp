package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record UpdateEmployeeRequest(
        String firstName,
        String lastName,
        String nicNumber,
        String type,
        String designation,
        String department,
        UUID projectSiteId,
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
        String status
) {}
