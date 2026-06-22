package com.erp.finance.web.dto;

import java.math.BigDecimal;

public record FinanceDashboardDto(
        BigDecimal totalPayables,
        BigDecimal overduePayables,
        BigDecimal totalBankBalance,
        long unreconciledTransactions,
        BigDecimal totalPettyCashBalance,
        BigDecimal pettyCashSpendThisMonth,
        AgeingSummary supplierAgeing
) {
    public record AgeingSummary(
            BigDecimal currentBalance,
            BigDecimal overdue30,
            BigDecimal overdue60,
            BigDecimal overdue90Plus,
            BigDecimal totalOutstanding
    ) {}
}
