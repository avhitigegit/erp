package com.erp.inventory.application;

import com.erp.inventory.api.GoodsReceivedEvent;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import com.erp.inventory.domain.Grn;
import com.erp.inventory.domain.GrnLine;
import com.erp.inventory.infrastructure.GrnRepository;
import com.erp.inventory.web.dto.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class GrnService {

    private final GrnRepository           grnRepository;
    private final StockLedgerService      stockLedgerService;
    private final PlatformApi             platformApi;
    private final ApplicationEventPublisher eventPublisher;

    @HasPermission("inventory:receive_goods")
    @Transactional
    public GrnDetailDto createGRN(CreateGrnRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        Grn grn = new Grn();
        grn.setCompanyId(companyId);
        grn.setGrnNumber(platformApi.nextDocumentNumber("GOODS_RECEIPT_NOTE"));
        grn.setPoId(request.poId());
        grn.setSupplierId(request.supplierId());
        grn.setStoreId(request.storeId());
        grn.setReceivedDate(request.receivedDate());
        grn.setReceivedBy(userId);
        grn.setPaymentType(request.paymentType());
        grn.setNotes(request.notes());
        grn.setCreatedBy(userId);
        grn.setUpdatedBy(userId);

        AtomicInteger lineNum = new AtomicInteger(1);
        for (GrnLineRequest lr : request.lines()) {
            BigDecimal lineTotal = lr.unitCost().multiply(lr.qtyReceived());
            GrnLine line = new GrnLine();
            line.setGrn(grn);
            line.setPoLineId(lr.poLineId());
            line.setItemId(lr.itemId());
            line.setQtyReceived(lr.qtyReceived());
            line.setUnitCost(lr.unitCost());
            line.setLineTotal(lineTotal);
            line.setDiscrepancyNote(lr.discrepancyNote());
            line.setLineNumber(lineNum.getAndIncrement());
            grn.getLines().add(line);
        }

        return toDetailDto(grnRepository.save(grn));
    }

    @HasPermission("inventory:receive_goods")
    @Transactional
    public GrnDetailDto confirmGRN(UUID grnId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();
        Grn grn = findOwned(grnId, companyId);

        if (!"draft".equals(grn.getStatus())) {
            throw new IllegalStateException(
                    "Only draft GRNs can be confirmed (current: " + grn.getStatus() + ")");
        }

        // Post stock movements for each line
        for (GrnLine line : grn.getLines()) {
            stockLedgerService.appendEntry(new StockMovement(
                    line.getItemId(), grn.getStoreId(), companyId,
                    "GRN", grn.getId(), line.getId(),
                    line.getQtyReceived(), BigDecimal.ZERO,
                    line.getUnitCost(), userId, null));
        }

        grn.setStatus("confirmed");
        grn.setUpdatedBy(userId);
        Grn saved = grnRepository.save(grn);

        // Publish cross-module event
        BigDecimal totalAmount = saved.getLines().stream()
                .map(GrnLine::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<GoodsReceivedEvent.ReceivedLine> eventLines = saved.getLines().stream()
                .map(l -> new GoodsReceivedEvent.ReceivedLine(
                        l.getItemId(), l.getPoLineId(),
                        l.getQtyReceived(), l.getUnitCost(), l.getLineTotal()))
                .toList();

        eventPublisher.publishEvent(new GoodsReceivedEvent(
                saved.getId(), saved.getGrnNumber(), saved.getPoId(),
                saved.getSupplierId(), saved.getStoreId(), companyId,
                eventLines, saved.getPaymentType(), totalAmount));

        log.info("GRN {} confirmed — {} lines posted to stock ledger", saved.getGrnNumber(), saved.getLines().size());
        return toDetailDto(saved);
    }

    @HasPermission("inventory:receive_goods")
    @Transactional
    public GrnDetailDto voidGRN(UUID grnId, String reason) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();
        Grn grn = findOwned(grnId, companyId);

        if (!"confirmed".equals(grn.getStatus())) {
            throw new IllegalStateException("Only confirmed GRNs can be voided");
        }

        // Post reversal entries
        for (GrnLine line : grn.getLines()) {
            stockLedgerService.appendEntry(new StockMovement(
                    line.getItemId(), grn.getStoreId(), companyId,
                    "GRN", grn.getId(), line.getId(),
                    BigDecimal.ZERO, line.getQtyReceived(),
                    line.getUnitCost(), userId, "VOID: " + reason));
        }

        grn.setStatus("voided");
        grn.setNotes(reason);
        grn.setUpdatedBy(userId);

        return toDetailDto(grnRepository.save(grn));
    }

    @Transactional(readOnly = true)
    public GrnDetailDto getGRN(UUID id) {
        return toDetailDto(findOwned(id, platformApi.getCurrentCompanyId()));
    }

    @Transactional(readOnly = true)
    public Page<GrnSummaryDto> listGRNs(UUID poId, UUID supplierId,
                                          UUID storeId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();

        Specification<Grn> spec =
                (root, query, cb) -> cb.equal(root.get("companyId"), companyId);

        if (poId != null)
            spec = spec.and((root, query, cb) -> cb.equal(root.get("poId"), poId));
        if (supplierId != null)
            spec = spec.and((root, query, cb) -> cb.equal(root.get("supplierId"), supplierId));
        if (storeId != null)
            spec = spec.and((root, query, cb) -> cb.equal(root.get("storeId"), storeId));

        return grnRepository.findAll(spec, pageable).map(this::toSummaryDto);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private Grn findOwned(UUID id, UUID companyId) {
        return grnRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("GRN not found: " + id));
    }

    private GrnDetailDto toDetailDto(Grn g) {
        List<GrnLineDto> lineDtos = g.getLines().stream()
                .map(l -> new GrnLineDto(l.getId(), l.getPoLineId(), l.getItemId(),
                        l.getQtyReceived(), l.getUnitCost(), l.getLineTotal(),
                        l.getDiscrepancyNote(), l.getLineNumber()))
                .toList();

        return new GrnDetailDto(g.getId(), g.getCompanyId(), g.getGrnNumber(),
                g.getPoId(), g.getSupplierId(), g.getStoreId(),
                g.getReceivedDate(), g.getPaymentType(), g.getStatus(),
                g.getNotes(), g.getCreatedAt(), g.getUpdatedAt(), lineDtos);
    }

    private GrnSummaryDto toSummaryDto(Grn g) {
        return new GrnSummaryDto(g.getId(), g.getGrnNumber(), g.getPoId(),
                g.getSupplierId(), g.getStoreId(), g.getReceivedDate(),
                g.getStatus(), g.getCreatedAt());
    }
}
