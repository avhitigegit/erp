package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record SalaryAdvanceDto(
        UUID id,
        UUID employeeId,
        String employeeName,
        BigDecimal amount,
        LocalDate requestDate,
        String reason,
        String status,
        BigDecimal outstandingBalance,
        BigDecimal monthlyDeduction,
        Instant approvedAt,
        Instant createdAt
) {}
