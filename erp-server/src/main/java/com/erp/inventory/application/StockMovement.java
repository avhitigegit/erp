package com.erp.inventory.application;

import java.math.BigDecimal;
import java.util.UUID;

record StockMovement(
        UUID itemId,
        UUID storeId,
        UUID companyId,
        String docType,
        UUID docId,
        UUID docLineId,
        BigDecimal qtyIn,
        BigDecimal qtyOut,
        BigDecimal unitCost,
        UUID createdBy,
        String notes
) {}
