package com.erp.inventory.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateItemRequest(
        String name,
        UUID categoryId,
        String unitOfMeasure,
        BigDecimal reorderLevel,
        String status
) {}
