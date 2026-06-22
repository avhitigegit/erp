package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AttendanceDto(
        UUID id,
        UUID employeeId,
        String employeeName,
        LocalDate attendanceDate,
        String status,
        LocalTime inTime,
        LocalTime outTime,
        BigDecimal overtimeHours,
        String source,
        String notes
) {}
