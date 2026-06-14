package com.erp.inventory.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockBalanceDto(
        UUID itemId,
        UUID storeId,
        BigDecimal qtyOnHand,
        BigDecimal avgCost,
        Instant lastUpdated
) {}
