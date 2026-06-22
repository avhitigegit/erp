package com.erp.platform.web.dto;

import java.math.BigDecimal;

public record ManagementDashboardDto(
        ProcurementKpis procurement,
        InventoryKpis inventory,
        FinanceKpis finance,
        HrKpis hr
) {
    public record ProcurementKpis(
            long openRequisitions,
            long pendingPOApprovals,
            BigDecimal committedSpend
    ) {}

    public record InventoryKpis(
            BigDecimal totalStockValue,
            long zeroStockItems,
            long pendingGrns
    ) {}

    public record FinanceKpis(
            BigDecimal totalPayables,
            BigDecimal overduePayables,
            BigDecimal bankBalance,
            long unreconciledTransactions
    ) {}

    public record HrKpis(
            long activeEmployees,
            long pendingLeaveRequests,
            long pendingApprovals
    ) {}
}
