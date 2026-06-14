package com.erp.inventory.application;

import com.erp.inventory.domain.StockTransfer;
import com.erp.inventory.domain.StockTransferLine;
import com.erp.inventory.infrastructure.StockBalanceRepository;
import com.erp.inventory.infrastructure.StockTransferRepository;
import com.erp.inventory.web.dto.*;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
public class StockTransferService {

    private final StockTransferRepository transferRepository;
    private final StockBalanceRepository balanceRepository;
    private final StockLedgerService stockLedgerService;
    private final PlatformApi platformApi;

    @Transactional
    public TransferDetailDto createTransfer(CreateTransferRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        if (request.fromStoreId().equals(request.toStoreId())) {
            throw new IllegalArgumentException("Source and destination stores must be different");
        }

        StockTransfer transfer = new StockTransfer();
        transfer.setCompanyId(companyId);
        transfer.setTransferNumber(platformApi.nextDocumentNumber("STOCK_TRANSFER"));
        transfer.setFromStoreId(request.fromStoreId());
        transfer.setToStoreId(request.toStoreId());
        transfer.setTransferDate(request.transferDate());
        transfer.setNotes(request.notes());
        transfer.setCreatedBy(userId);

        AtomicInteger lineNum = new AtomicInteger(1);
        for (TransferLineRequest lr : request.lines()) {
            StockTransferLine line = new StockTransferLine();
            line.setTransfer(transfer);
            line.setItemId(lr.itemId());
            line.setQuantity(lr.quantity());
            line.setUnitCost(lr.unitCost());
            line.setLineNumber(lineNum.getAndIncrement());
            transfer.getLines().add(line);
        }

        return toDetailDto(transferRepository.save(transfer));
    }

    @Transactional
    public TransferDetailDto completeTransfer(UUID transferId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();
        StockTransfer transfer = findOwned(transferId, companyId);

        if (!"draft".equals(transfer.getStatus())) {
            throw new IllegalStateException(
                    "Only draft transfers can be completed (current: " + transfer.getStatus() + ")");
        }

        // Validate sufficient stock in source store
        for (StockTransferLine line : transfer.getLines()) {
            BigDecimal onHand = balanceRepository
                    .findByItemIdAndStoreId(line.getItemId(), transfer.getFromStoreId())
                    .map(b -> b.getQtyOnHand())
                    .orElse(BigDecimal.ZERO);
            if (onHand.compareTo(line.getQuantity()) < 0) {
                throw new IllegalStateException(
                        "Insufficient stock in source store for item " + line.getItemId() +
                        ": required " + line.getQuantity() + ", available " + onHand);
            }
        }

        for (StockTransferLine line : transfer.getLines()) {
            stockLedgerService.appendEntry(new StockMovement(
                    line.getItemId(), transfer.getFromStoreId(), companyId,
                    "TRANSFER_OUT", transfer.getId(), line.getId(),
                    BigDecimal.ZERO, line.getQuantity(),
                    line.getUnitCost(), userId, null));

            stockLedgerService.appendEntry(new StockMovement(
                    line.getItemId(), transfer.getToStoreId(), companyId,
                    "TRANSFER_IN", transfer.getId(), line.getId(),
                    line.getQuantity(), BigDecimal.ZERO,
                    line.getUnitCost(), userId, null));
        }

        transfer.setStatus("completed");
        return toDetailDto(transferRepository.save(transfer));
    }

    @Transactional(readOnly = true)
    public TransferDetailDto getTransfer(UUID id) {
        return toDetailDto(findOwned(id, platformApi.getCurrentCompanyId()));
    }

    @Transactional(readOnly = true)
    public Page<TransferSummaryDto> listTransfers(UUID storeId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Specification<StockTransfer> spec =
                (root, query, cb) -> cb.equal(root.get("companyId"), companyId);
        if (storeId != null) {
            spec = spec.and((root, query, cb) ->
                    cb.or(
                        cb.equal(root.get("fromStoreId"), storeId),
                        cb.equal(root.get("toStoreId"), storeId)
                    ));
        }
        return transferRepository.findAll(spec, pageable).map(this::toSummaryDto);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private StockTransfer findOwned(UUID id, UUID companyId) {
        return transferRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Transfer not found: " + id));
    }

    private TransferDetailDto toDetailDto(StockTransfer t) {
        List<TransferLineDto> lineDtos = t.getLines().stream()
                .map(l -> new TransferLineDto(l.getId(), l.getItemId(),
                        l.getQuantity(), l.getUnitCost(), l.getLineNumber()))
                .toList();
        return new TransferDetailDto(t.getId(), t.getCompanyId(), t.getTransferNumber(),
                t.getFromStoreId(), t.getToStoreId(), t.getTransferDate(),
                t.getStatus(), t.getNotes(), t.getCreatedAt(), lineDtos);
    }

    private TransferSummaryDto toSummaryDto(StockTransfer t) {
        return new TransferSummaryDto(t.getId(), t.getTransferNumber(),
                t.getFromStoreId(), t.getToStoreId(), t.getTransferDate(),
                t.getStatus(), t.getCreatedAt());
    }
}
