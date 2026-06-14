package com.erp.inventory.web.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record CreateItemCategoryRequest(
        @NotBlank String code,
        @NotBlank String name,
        String description,
        UUID parentId
) {}
