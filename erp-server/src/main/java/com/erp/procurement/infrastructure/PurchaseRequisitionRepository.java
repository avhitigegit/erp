package com.erp.procurement.infrastructure;

import com.erp.procurement.domain.PurchaseRequisition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface PurchaseRequisitionRepository extends JpaRepository<PurchaseRequisition, UUID>,
        JpaSpecificationExecutor<PurchaseRequisition> {

    Optional<PurchaseRequisition> findByCompanyIdAndId(UUID companyId, UUID id);

    Page<PurchaseRequisition> findByCompanyId(UUID companyId, Pageable pageable);

    Page<PurchaseRequisition> findByCompanyIdAndStatus(UUID companyId, String status, Pageable pageable);

    Page<PurchaseRequisition> findByCompanyIdAndRequesterId(UUID companyId, UUID requesterId, Pageable pageable);
}
