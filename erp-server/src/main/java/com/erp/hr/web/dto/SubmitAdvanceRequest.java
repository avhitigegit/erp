package com.erp.hr.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SubmitAdvanceRequest(
        @NotNull UUID employeeId,
        @NotNull @Positive BigDecimal amount,
        @NotNull LocalDate requestDate,
        String reason,
        BigDecimal monthlyDeduction
) {}
