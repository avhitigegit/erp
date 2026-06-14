package com.erp.inventory.web.dto;

import java.util.List;
import java.util.UUID;

public record ItemCategoryDto(
        UUID id,
        UUID companyId,
        UUID parentId,
        String code,
        String name,
        String description,
        String status,
        List<ItemCategoryDto> children
) {}
