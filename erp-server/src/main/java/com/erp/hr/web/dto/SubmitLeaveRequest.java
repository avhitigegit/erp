package com.erp.hr.web.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record SubmitLeaveRequest(
        @NotNull UUID employeeId,
        @NotNull UUID leaveTypeId,
        @NotNull LocalDate fromDate,
        @NotNull LocalDate toDate,
        String reason
) {}
