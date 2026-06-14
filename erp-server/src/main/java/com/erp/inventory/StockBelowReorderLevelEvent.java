package com.erp.inventory;

import java.math.BigDecimal;
import java.util.UUID;

public record StockBelowReorderLevelEvent(
        UUID itemId,
        UUID storeId,
        UUID companyId,
        BigDecimal currentQty
) {}
