package com.erp.platform.api;

import java.util.UUID;

public record ProjectSiteDto(
        UUID id,
        UUID companyId,
        String code,
        String name,
        String type,
        String status
) {}
