package com.erp.procurement.infrastructure;

import com.erp.procurement.domain.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID>,
        JpaSpecificationExecutor<PurchaseOrder> {

    Optional<PurchaseOrder> findByCompanyIdAndId(UUID companyId, UUID id);

    Page<PurchaseOrder> findByCompanyId(UUID companyId, Pageable pageable);

    Page<PurchaseOrder> findByCompanyIdAndStatus(UUID companyId, String status, Pageable pageable);

    Page<PurchaseOrder> findByCompanyIdAndSupplierId(UUID companyId, UUID supplierId, Pageable pageable);
}
