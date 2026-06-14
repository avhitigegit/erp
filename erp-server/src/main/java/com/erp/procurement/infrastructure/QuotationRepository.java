package com.erp.procurement.infrastructure;

import com.erp.procurement.domain.Quotation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuotationRepository extends JpaRepository<Quotation, UUID> {

    List<Quotation> findByRequisitionId(UUID requisitionId);

    List<Quotation> findByCompanyIdAndSupplierId(UUID companyId, UUID supplierId);
}
