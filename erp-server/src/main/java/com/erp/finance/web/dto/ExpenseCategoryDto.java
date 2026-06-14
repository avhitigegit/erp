package com.erp.finance.web.dto;

import java.util.UUID;

public record ExpenseCategoryDto(
        UUID id,
        UUID companyId,
        String name,
        UUID defaultAccountId,
        String status
) {}
