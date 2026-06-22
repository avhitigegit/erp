package com.erp.hr.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record RecordAttendanceRequest(
        @NotNull UUID employeeId,
        @NotNull LocalDate attendanceDate,
        @NotBlank String status,
        LocalTime inTime,
        LocalTime outTime,
        BigDecimal overtimeHours,
        String notes
) {}
