package com.erp.inventory.application;

import com.erp.platform.api.PlatformApi;
import com.erp.inventory.domain.StockBalance;
import com.erp.inventory.domain.StockLedger;
import com.erp.inventory.infrastructure.StockBalanceRepository;
import com.erp.inventory.infrastructure.StockLedgerRepository;
import com.erp.inventory.web.dto.StockBalanceDto;
import com.erp.inventory.web.dto.StockLedgerDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockLedgerService {

    private final StockLedgerRepository ledgerRepository;
    private final StockBalanceRepository balanceRepository;
    private final PlatformApi platformApi;

    @Transactional
    public StockLedger appendEntry(StockMovement movement) {
        // Lock the balance row (or create it) to prevent concurrent write races
        StockBalance balance = balanceRepository
                .findForUpdate(movement.itemId(), movement.storeId())
                .orElseGet(() -> {
                    StockBalance b = new StockBalance();
                    b.setCompanyId(movement.companyId());
                    b.setItemId(movement.itemId());
                    b.setStoreId(movement.storeId());
                    b.setQtyOnHand(BigDecimal.ZERO);
                    b.setAvgCost(BigDecimal.ZERO);
                    b.setLastUpdated(Instant.now());
                    return b;
                });

        BigDecimal prevQty     = balance.getQtyOnHand();
        BigDecimal prevAvgCost = balance.getAvgCost();
        BigDecimal qtyIn       = movement.qtyIn()  != null ? movement.qtyIn()  : BigDecimal.ZERO;
        BigDecimal qtyOut      = movement.qtyOut() != null ? movement.qtyOut() : BigDecimal.ZERO;

        // Weighted average cost — only updated on receipts (qty_in)
        BigDecimal newAvgCost = prevAvgCost;
        if (qtyIn.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal totalValue = prevQty.multiply(prevAvgCost)
                    .add(qtyIn.multiply(movement.unitCost()));
            BigDecimal newQty = prevQty.add(qtyIn);
            newAvgCost = newQty.compareTo(BigDecimal.ZERO) > 0
                    ? totalValue.divide(newQty, 2, RoundingMode.HALF_UP)
                    : movement.unitCost();
        }

        BigDecimal newBalance = prevQty.add(qtyIn).subtract(qtyOut);

        // Append ledger row
        StockLedger entry = new StockLedger();
        entry.setCompanyId(movement.companyId());
        entry.setItemId(movement.itemId());
        entry.setStoreId(movement.storeId());
        entry.setTransactionDate(Instant.now());
        entry.setDocType(movement.docType());
        entry.setDocId(movement.docId());
        entry.setDocLineId(movement.docLineId());
        entry.setQtyIn(qtyIn);
        entry.setQtyOut(qtyOut);
        entry.setUnitCost(movement.unitCost());
        entry.setRunningBalance(newBalance);
        entry.setRunningAvgCost(newAvgCost);
        entry.setNotes(movement.notes());
        entry.setCreatedBy(movement.createdBy());
        entry.setCreatedAt(Instant.now());

        StockLedger saved = ledgerRepository.save(entry);

        // Update balance cache
        balance.setQtyOnHand(newBalance);
        balance.setAvgCost(newAvgCost);
        balance.setLastUpdated(Instant.now());
        balanceRepository.save(balance);

        return saved;
    }

    @Transactional(readOnly = true)
    public StockBalanceDto getCurrentBalance(UUID itemId, UUID storeId) {
        return balanceRepository.findByItemIdAndStoreId(itemId, storeId)
                .map(b -> new StockBalanceDto(b.getItemId(), b.getStoreId(),
                        b.getQtyOnHand(), b.getAvgCost(), b.getLastUpdated()))
                .orElse(new StockBalanceDto(itemId, storeId,
                        BigDecimal.ZERO, BigDecimal.ZERO, null));
    }

    @Transactional(readOnly = true)
    public List<StockBalanceDto> getBalancesByStore(UUID storeId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return balanceRepository.findByCompanyIdAndStoreId(companyId, storeId).stream()
                .map(b -> new StockBalanceDto(b.getItemId(), b.getStoreId(),
                        b.getQtyOnHand(), b.getAvgCost(), b.getLastUpdated()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StockLedgerDto> getLedger(UUID itemId, UUID storeId,
                                           LocalDate from, LocalDate to) {
        Instant fromInstant = from != null
                ? from.atStartOfDay(ZoneOffset.UTC).toInstant() : Instant.EPOCH;
        Instant toInstant = to != null
                ? to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : Instant.now();

        return ledgerRepository
                .findByItemAndStoreAndDateRange(itemId, storeId, fromInstant, toInstant)
                .stream().map(this::toDto).toList();
    }

    private StockLedgerDto toDto(StockLedger e) {
        return new StockLedgerDto(e.getId(), e.getItemId(), e.getStoreId(),
                e.getTransactionDate(), e.getDocType(), e.getDocId(),
                e.getQtyIn(), e.getQtyOut(), e.getUnitCost(),
                e.getRunningBalance(), e.getRunningAvgCost(), e.getNotes());
    }
}
