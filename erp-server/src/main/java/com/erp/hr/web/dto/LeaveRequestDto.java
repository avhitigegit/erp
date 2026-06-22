package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record LeaveRequestDto(
        UUID id,
        String requestNumber,
        UUID employeeId,
        String employeeName,
        UUID leaveTypeId,
        String leaveTypeName,
        LocalDate fromDate,
        LocalDate toDate,
        BigDecimal daysRequested,
        String reason,
        String status,
        Instant createdAt
) {}
