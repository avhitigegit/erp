package com.erp.procurement.infrastructure;

import com.erp.procurement.domain.QuotationLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QuotationLineRepository extends JpaRepository<QuotationLine, UUID> {

    List<QuotationLine> findByQuotationId(UUID quotationId);

    List<QuotationLine> findByPrLineId(UUID prLineId);
}
