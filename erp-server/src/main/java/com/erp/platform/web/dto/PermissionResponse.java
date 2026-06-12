package com.erp.platform.web.dto;

import java.util.UUID;

public record PermissionResponse(
        UUID id,
        String module,
        String action,
        String description
) {}
