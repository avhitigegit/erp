package com.erp.finance.web.dto;

import java.util.UUID;

public record UpdateExpenseCategoryRequest(
        String name,
        UUID defaultAccountId,
        String status
) {}
