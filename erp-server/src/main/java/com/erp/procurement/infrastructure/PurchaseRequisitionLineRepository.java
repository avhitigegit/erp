package com.erp.procurement.infrastructure;

import com.erp.procurement.domain.PurchaseRequisitionLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PurchaseRequisitionLineRepository extends JpaRepository<PurchaseRequisitionLine, UUID> {

    List<PurchaseRequisitionLine> findByRequisitionIdOrderByLineNumberAsc(UUID requisitionId);
}
