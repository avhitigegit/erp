package com.erp.procurement.infrastructure;

import com.erp.procurement.domain.PurchaseOrderLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PurchaseOrderLineRepository extends JpaRepository<PurchaseOrderLine, UUID> {

    List<PurchaseOrderLine> findByPurchaseOrderIdOrderByLineNumberAsc(UUID purchaseOrderId);
}
