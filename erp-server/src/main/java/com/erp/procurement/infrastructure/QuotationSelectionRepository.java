package com.erp.procurement.infrastructure;

import com.erp.procurement.domain.QuotationSelection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface QuotationSelectionRepository extends JpaRepository<QuotationSelection, UUID> {

    Optional<QuotationSelection> findByRequisitionId(UUID requisitionId);
}
