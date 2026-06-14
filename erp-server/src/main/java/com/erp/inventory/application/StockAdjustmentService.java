package com.erp.inventory.application;

import com.erp.inventory.domain.StockAdjustment;
import com.erp.inventory.domain.StockAdjustmentLine;
import com.erp.inventory.infrastructure.StockAdjustmentRepository;
import com.erp.inventory.infrastructure.StockBalanceRepository;
import com.erp.inventory.web.dto.*;
import com.erp.platform.api.ApprovalCompletedEvent;
import com.erp.platform.api.ApprovalRejectedEvent;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockAdjustmentService {

    private static final String DOC_TYPE = "STOCK_ADJUSTMENT";

    private final StockAdjustmentRepository adjustmentRepository;
    private final StockBalanceRepository balanceRepository;
    private final StockLedgerService stockLedgerService;
    private final PlatformApi platformApi;

    @HasPermission("inventory:adjust_stock")
    @Transactional
    public AdjustmentDetailDto createAdjustment(CreateAdjustmentRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        StockAdjustment adjustment = new StockAdjustment();
        adjustment.setCompanyId(companyId);
        adjustment.setAdjustmentNumber(platformApi.nextDocumentNumber(DOC_TYPE));
        adjustment.setStoreId(request.storeId());
        adjustment.setAdjustmentDate(request.adjustmentDate());
        adjustment.setReasonCode(request.reasonCode());
        adjustment.setReasonDetail(request.reasonDetail());
        adjustment.setCreatedBy(userId);

        BigDecimal totalImpact = BigDecimal.ZERO;
        AtomicInteger lineNum = new AtomicInteger(1);
        for (AdjustmentLineRequest lr : request.lines()) {
            BigDecimal onHand = balanceRepository
                    .findByItemIdAndStoreId(lr.itemId(), request.storeId())
                    .map(b -> b.getQtyOnHand())
                    .orElse(BigDecimal.ZERO);
            StockAdjustmentLine line = new StockAdjustmentLine();
            line.setAdjustment(adjustment);
            line.setItemId(lr.itemId());
            line.setQtyChange(lr.qtyChange());
            line.setUnitCost(lr.unitCost());
            line.setCurrentBalance(onHand);
            line.setLineNumber(lineNum.getAndIncrement());
            adjustment.getLines().add(line);
            totalImpact = totalImpact.add(lr.qtyChange().abs().multiply(lr.unitCost()));
        }

        StockAdjustment saved = adjustmentRepository.save(adjustment);

        UUID instanceId = platformApi.initiateApproval(
                DOC_TYPE, saved.getId(), saved.getAdjustmentNumber(), totalImpact);
        saved.setApprovalInstanceId(instanceId);

        return toDetailDto(adjustmentRepository.save(saved));
    }

    @EventListener
    @Transactional
    public void onApprovalCompleted(ApprovalCompletedEvent event) {
        if (!DOC_TYPE.equals(event.documentType())) return;
        adjustmentRepository.findById(event.documentId()).ifPresent(this::applyAdjustment);
    }

    @EventListener
    @Transactional
    public void onApprovalRejected(ApprovalRejectedEvent event) {
        if (!DOC_TYPE.equals(event.documentType())) return;
        adjustmentRepository.findById(event.documentId()).ifPresent(adjustment -> {
            adjustment.setStatus("rejected");
            adjustmentRepository.save(adjustment);
        });
    }

    @Transactional
    public AdjustmentDetailDto voidAdjustment(UUID adjustmentId, String reason) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();
        StockAdjustment adjustment = findOwned(adjustmentId, companyId);

        if (!"pending_approval".equals(adjustment.getStatus()) &&
                !"approved".equals(adjustment.getStatus())) {
            throw new IllegalStateException(
                    "Only pending or approved adjustments can be voided (current: " +
                    adjustment.getStatus() + ")");
        }

        if ("approved".equals(adjustment.getStatus())) {
            for (StockAdjustmentLine line : adjustment.getLines()) {
                BigDecimal qtyChange = line.getQtyChange();
                BigDecimal qtyIn  = qtyChange.compareTo(BigDecimal.ZERO) < 0
                        ? qtyChange.abs() : BigDecimal.ZERO;
                BigDecimal qtyOut = qtyChange.compareTo(BigDecimal.ZERO) > 0
                        ? qtyChange : BigDecimal.ZERO;
                stockLedgerService.appendEntry(new StockMovement(
                        line.getItemId(), adjustment.getStoreId(), companyId,
                        "ADJUSTMENT", adjustment.getId(), line.getId(),
                        qtyIn, qtyOut,
                        line.getUnitCost(), userId, "VOID: " + reason));
            }
        }

        adjustment.setStatus("voided");
        return toDetailDto(adjustmentRepository.save(adjustment));
    }

    @Transactional(readOnly = true)
    public AdjustmentDetailDto getAdjustment(UUID id) {
        return toDetailDto(findOwned(id, platformApi.getCurrentCompanyId()));
    }

    @Transactional(readOnly = true)
    public Page<AdjustmentSummaryDto> listAdjustments(UUID storeId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Specification<StockAdjustment> spec =
                (root, query, cb) -> cb.equal(root.get("companyId"), companyId);
        if (storeId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("storeId"), storeId));
        }
        return adjustmentRepository.findAll(spec, pageable).map(this::toSummaryDto);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private void applyAdjustment(StockAdjustment adjustment) {
        UUID userId = adjustment.getCreatedBy();
        for (StockAdjustmentLine line : adjustment.getLines()) {
            BigDecimal qtyChange = line.getQtyChange();
            BigDecimal qtyIn  = qtyChange.compareTo(BigDecimal.ZERO) > 0
                    ? qtyChange : BigDecimal.ZERO;
            BigDecimal qtyOut = qtyChange.compareTo(BigDecimal.ZERO) < 0
                    ? qtyChange.abs() : BigDecimal.ZERO;
            stockLedgerService.appendEntry(new StockMovement(
                    line.getItemId(), adjustment.getStoreId(), adjustment.getCompanyId(),
                    "ADJUSTMENT", adjustment.getId(), line.getId(),
                    qtyIn, qtyOut,
                    line.getUnitCost(), userId, null));
        }
        adjustment.setStatus("approved");
        adjustmentRepository.save(adjustment);
        log.info("Adjustment {} applied to stock", adjustment.getAdjustmentNumber());
    }

    private StockAdjustment findOwned(UUID id, UUID companyId) {
        return adjustmentRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Adjustment not found: " + id));
    }

    private AdjustmentDetailDto toDetailDto(StockAdjustment a) {
        List<AdjustmentLineDto> lineDtos = a.getLines().stream()
                .map(l -> new AdjustmentLineDto(l.getId(), l.getItemId(),
                        l.getQtyChange(), l.getUnitCost(), l.getCurrentBalance(), l.getLineNumber()))
                .toList();
        return new AdjustmentDetailDto(a.getId(), a.getCompanyId(), a.getAdjustmentNumber(),
                a.getStoreId(), a.getAdjustmentDate(), a.getReasonCode(), a.getReasonDetail(),
                a.getStatus(), a.getApprovalInstanceId(), a.getCreatedAt(), lineDtos);
    }

    private AdjustmentSummaryDto toSummaryDto(StockAdjustment a) {
        return new AdjustmentSummaryDto(a.getId(), a.getAdjustmentNumber(), a.getStoreId(),
                a.getReasonCode(), a.getStatus(), a.getAdjustmentDate(), a.getCreatedAt());
    }
}
