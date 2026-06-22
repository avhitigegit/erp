package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PayslipDto(
        UUID id,
        UUID employeeId,
        String empNumber,
        String empName,
        int periodYear,
        int periodMonth,
        BigDecimal daysWorked,
        BigDecimal otHours,
        BigDecimal grossSalary,
        BigDecimal totalDeductions,
        BigDecimal netSalary,
        BigDecimal epfEmployee,
        BigDecimal epfEmployer,
        BigDecimal etf,
        BigDecimal advanceDeduction,
        String bankName,
        String branch,
        String accountNumber,
        List<PayslipLineDto> lines
) {}
