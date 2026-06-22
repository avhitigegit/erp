package com.erp.hr.api;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Published after a payroll run is posted so Finance can auto-journal the payroll expense.
 */
public record PayrollRunPostedEvent(
        UUID runId,
        UUID companyId,
        UUID postedBy,
        int periodYear,
        int periodMonth,
        BigDecimal totalGross,
        BigDecimal totalNetPay,
        BigDecimal totalEpfEmployee,
        BigDecimal totalEpfEmployer,
        BigDecimal totalEtf
) {}
