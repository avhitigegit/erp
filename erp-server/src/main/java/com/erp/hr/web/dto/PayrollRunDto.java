package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PayrollRunDto(
        UUID id,
        String runNumber,
        int periodYear,
        int periodMonth,
        String runType,
        String status,
        BigDecimal totalGross,
        BigDecimal totalNet,
        BigDecimal totalEpfEmployee,
        BigDecimal totalEpfEmployer,
        BigDecimal totalEtf,
        BigDecimal totalAdvanceDeduction,
        Instant approvedAt,
        Instant postedAt,
        Instant createdAt
) {}
