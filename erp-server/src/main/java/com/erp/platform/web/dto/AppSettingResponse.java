package com.erp.platform.web.dto;

import java.util.UUID;

public record AppSettingResponse(
        UUID id,
        UUID companyId,
        String key,
        String value,
        String valueType,
        String description
) {}
