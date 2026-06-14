package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.StockBalance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;



public interface StockBalanceRepository extends JpaRepository<StockBalance, UUID> {

    // Locking read — use only in write transactions (appendEntry)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM StockBalance b WHERE b.itemId = :itemId AND b.storeId = :storeId")
    Optional<StockBalance> findForUpdate(@Param("itemId") UUID itemId, @Param("storeId") UUID storeId);

    // Non-locking read — safe for readOnly transactions
    Optional<StockBalance> findByItemIdAndStoreId(UUID itemId, UUID storeId);

    List<StockBalance> findByCompanyIdAndStoreId(UUID companyId, UUID storeId);

    List<StockBalance> findByCompanyIdAndItemId(UUID companyId, UUID itemId);

    @Query(nativeQuery = true, value =
            "SELECT sb.* FROM inventory.stock_balance sb " +
            "JOIN inventory.item i ON i.id = sb.item_id " +
            "WHERE i.reorder_level IS NOT NULL " +
            "AND sb.qty_on_hand <= i.reorder_level " +
            "AND i.deleted = false")
    List<StockBalance> findAllBelowReorderLevel();
}
