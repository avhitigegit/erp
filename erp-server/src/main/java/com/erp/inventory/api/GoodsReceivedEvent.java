package com.erp.inventory.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record GoodsReceivedEvent(
        UUID grnId,
        String grnNumber,
        UUID poId,
        UUID supplierId,
        UUID storeId,
        UUID companyId,
        List<ReceivedLine> lines,
        String paymentType,
        BigDecimal totalAmount
) {
    public record ReceivedLine(
            UUID itemId,
            UUID poLineId,
            BigDecimal qtyReceived,
            BigDecimal unitCost,
            BigDecimal lineTotal
    ) {}
}
