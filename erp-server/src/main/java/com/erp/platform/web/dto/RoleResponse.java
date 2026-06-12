package com.erp.platform.web.dto;

import java.util.List;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        UUID companyId,
        String name,
        String description,
        List<String> permissions
) {}
