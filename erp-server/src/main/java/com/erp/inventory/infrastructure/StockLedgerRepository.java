package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.StockLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface StockLedgerRepository extends JpaRepository<StockLedger, UUID> {

    @Query("SELECT s FROM StockLedger s WHERE s.itemId = :itemId AND s.storeId = :storeId " +
           "AND s.transactionDate >= :from AND s.transactionDate <= :to " +
           "ORDER BY s.transactionDate ASC")
    List<StockLedger> findByItemAndStoreAndDateRange(
            @Param("itemId")  UUID itemId,
            @Param("storeId") UUID storeId,
            @Param("from")    Instant from,
            @Param("to")      Instant to);
}
