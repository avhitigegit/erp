package com.erp.finance.web.dto;

import java.util.UUID;

public record UpdateAccountRequest(
        String name,
        UUID parentId,
        Boolean isActive
) {}
