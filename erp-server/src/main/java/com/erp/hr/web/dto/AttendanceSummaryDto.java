package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record AttendanceSummaryDto(
        UUID employeeId,
        String employeeName,
        int year,
        int month,
        long presentDays,
        long absentDays,
        long halfDays,
        long onLeaveDays,
        BigDecimal totalOvertimeHours
) {}
