package com.erp.platform.web.dto;

import java.util.UUID;

public record ProjectSiteResponse(
        UUID id,
        UUID companyId,
        String code,
        String name,
        String type,
        String status
) {}
