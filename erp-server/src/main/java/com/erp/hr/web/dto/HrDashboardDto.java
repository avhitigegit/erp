package com.erp.hr.web.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record HrDashboardDto(
        long activeEmployees,
        long onLeaveToday,
        long pendingLeaveRequests,
        BigDecimal currentMonthPayrollCost,
        List<SiteCostRow> payrollBySite
) {
    public record SiteCostRow(
            UUID projectSiteId,
            int headcount,
            BigDecimal totalGross,
            BigDecimal totalNetPay
    ) {}
}
