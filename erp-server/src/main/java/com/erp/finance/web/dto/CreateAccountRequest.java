package com.erp.finance.web.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record CreateAccountRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotBlank String accountType,
        UUID parentId
) {}
