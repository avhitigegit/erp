package com.erp.inventory.api;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemDto(
        UUID id,
        UUID companyId,
        String code,
        String name,
        UUID categoryId,
        String categoryName,
        String unitOfMeasure,
        BigDecimal reorderLevel,
        BigDecimal averageCost,
        String status
) {}
