package com.erp.platform.web.dto;

import jakarta.validation.constraints.NotBlank;

public record ProjectSiteRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotBlank String type,
        String status
) {}
