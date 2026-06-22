package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record AgeingReportDto(
        BigDecimal currentTotal,
        BigDecimal overdue30Total,
        BigDecimal overdue60Total,
        BigDecimal overdue90PlusTotal,
        BigDecimal grandTotal,
        List<AgeingSupplierLine> bySupplier
) {
    public record AgeingSupplierLine(
            java.util.UUID supplierId,
            BigDecimal current,
            BigDecimal overdue30,
            BigDecimal overdue60,
            BigDecimal overdue90Plus,
            BigDecimal total
    ) {}
}
