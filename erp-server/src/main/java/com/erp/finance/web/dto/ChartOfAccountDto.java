package com.erp.finance.web.dto;

import java.util.UUID;

public record ChartOfAccountDto(
        UUID id,
        UUID companyId,
        String code,
        String name,
        String accountType,
        UUID parentId,
        boolean isSystem,
        boolean isActive
) {}
