package com.erp.finance.web.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record CreateExpenseCategoryRequest(
        @NotBlank String name,
        UUID defaultAccountId
) {}
