package com.erp.procurement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PurchaseOrderIssuedEvent(
        UUID poId,
        String poNumber,
        UUID supplierId,
        UUID companyId,
        BigDecimal totalAmount,
        String paymentType,
        LocalDate expectedDeliveryDate
) {}
