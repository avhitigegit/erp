package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.StockAdjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface StockAdjustmentRepository extends JpaRepository<StockAdjustment, UUID>,
        JpaSpecificationExecutor<StockAdjustment> {

    Optional<StockAdjustment> findByCompanyIdAndId(UUID companyId, UUID id);
}
