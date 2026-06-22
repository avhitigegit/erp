package com.erp.finance.web.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record BudgetDto(
        UUID id,
        UUID companyId,
        int year,
        UUID categoryId,
        UUID projectSiteId,
        String notes,
        BigDecimal annualTotal,
        List<BudgetLineDto> lines
) {}
