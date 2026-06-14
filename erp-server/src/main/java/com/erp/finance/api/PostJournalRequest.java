package com.erp.finance.api;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PostJournalRequest(
        UUID companyId,
        UUID postedBy,
        String sourceType,
        UUID sourceId,
        String description,
        LocalDate entryDate,
        List<Line> lines
) {
    public record Line(
            UUID accountId,
            BigDecimal debit,
            BigDecimal credit,
            UUID projectSiteId,
            UUID supplierId,
            UUID employeeId,
            String description
    ) {}
}
