package com.erp.procurement.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProcurementDashboardDto(
        long openPRs,
        long activePOs,
        BigDecimal totalCommittedValue,
        long pendingGrns,
        List<StatusCount> prByStatus,
        List<SpendRow> topSpendCategories
) {
    public record StatusCount(String status, long count) {}

    public record SpendRow(String categoryName, BigDecimal totalSpend) {}
}
