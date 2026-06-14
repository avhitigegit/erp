package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.StockTransfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface StockTransferRepository extends JpaRepository<StockTransfer, UUID>,
        JpaSpecificationExecutor<StockTransfer> {

    Optional<StockTransfer> findByCompanyIdAndId(UUID companyId, UUID id);
}
