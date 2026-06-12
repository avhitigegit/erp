package com.erp.platform.web.dto;

import java.util.List;
import java.util.UUID;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        UUID userId,
        String username,
        UUID companyId,
        List<String> permissions
) {}
