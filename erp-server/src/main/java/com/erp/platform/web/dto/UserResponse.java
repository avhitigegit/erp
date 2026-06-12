package com.erp.platform.web.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        UUID companyId,
        String username,
        String email,
        String status,
        UUID employeeId,
        List<String> roles,
        Instant createdAt
) {}
