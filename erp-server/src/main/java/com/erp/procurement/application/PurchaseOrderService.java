package com.erp.procurement.application;

import com.erp.inventory.api.GoodsReceivedEvent;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import com.erp.procurement.PurchaseOrderIssuedEvent;
import com.erp.procurement.domain.*;
import com.erp.procurement.infrastructure.*;
import com.erp.procurement.web.dto.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseOrderService {

    private static final Set<String> CANCELLABLE = Set.of("draft", "issued");

    private final PurchaseOrderRepository          poRepository;
    private final PurchaseOrderLineRepository      poLineRepository;
    private final PurchaseRequisitionRepository    prRepository;
    private final QuotationRepository              quotationRepository;
    private final QuotationSelectionRepository     selectionRepository;
    private final SupplierRepository               supplierRepository;
    private final PlatformApi                      platformApi;
    private final ApplicationEventPublisher        eventPublisher;

    @HasPermission("procurement:create_po")
    @Transactional
    public PODetailDto createPOFromQuotation(FromQuotationPORequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        PurchaseRequisition pr = findOwnedPR(request.requisitionId(), companyId);

        QuotationSelection selection = selectionRepository
                .findByRequisitionId(request.requisitionId())
                .orElseThrow(() -> new IllegalStateException(
                        "No quotation has been selected for PR: " + pr.getPrNumber()));

        Quotation quotation = quotationRepository.findById(selection.getSelectedQuotationId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Selected quotation not found: " + selection.getSelectedQuotationId()));

        // Build a map of prLineId → PR line for item/UoM lookup
        Map<UUID, PurchaseRequisitionLine> prLinesById = pr.getLines().stream()
                .collect(Collectors.toMap(PurchaseRequisitionLine::getId, l -> l));

        PurchaseOrder po = new PurchaseOrder();
        po.setCompanyId(companyId);
        po.setPoNumber(platformApi.nextDocumentNumber("PURCHASE_ORDER"));
        po.setSupplierId(quotation.getSupplierId());
        po.setRequisitionId(pr.getId());
        po.setQuotationId(quotation.getId());
        po.setPaymentType(quotation.getPaymentTerms());
        po.setCreditDays(quotation.getCreditDays());
        po.setOrderDate(LocalDate.now());
        po.setExpectedDeliveryDate(request.expectedDeliveryDate());
        po.setNotes(request.notes());
        po.setDirectPurchase(false);
        po.setCreatedBy(userId);
        po.setUpdatedBy(userId);

        AtomicInteger lineNum = new AtomicInteger(1);
        BigDecimal total = BigDecimal.ZERO;

        for (QuotationLine ql : quotation.getLines()) {
            PurchaseRequisitionLine prLine = prLinesById.get(ql.getPrLineId());
            if (prLine == null) continue;

            BigDecimal lineTotal = ql.getUnitPrice().multiply(prLine.getQuantity());
            total = total.add(lineTotal);

            PurchaseOrderLine pol = new PurchaseOrderLine();
            pol.setPurchaseOrder(po);
            pol.setPrLineId(prLine.getId());
            pol.setItemId(prLine.getItemId());
            pol.setQuantityOrdered(prLine.getQuantity());
            pol.setUnitPrice(ql.getUnitPrice());
            pol.setLineTotal(lineTotal);
            pol.setUnitOfMeasure(prLine.getUnitOfMeasure());
            pol.setLineNumber(lineNum.getAndIncrement());
            po.getLines().add(pol);
        }

        po.setTotalAmount(total);

        // Transition PR to po_raised
        pr.setStatus("po_raised");
        prRepository.save(pr);

        Supplier supplier = findSupplier(quotation.getSupplierId(), companyId);
        return toDetailDto(poRepository.save(po), supplier.getName());
    }

    @HasPermission("procurement:create_po")
    @Transactional
    public PODetailDto createDirectPO(CreateDirectPORequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        BigDecimal threshold = platformApi.getDirectPurchaseThreshold();
        BigDecimal total = request.lines().stream()
                .map(l -> l.unitPrice().multiply(l.quantityOrdered()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (total.compareTo(threshold) > 0) {
            throw new IllegalArgumentException(
                    "Direct purchase total (" + total + ") exceeds threshold (" + threshold + "). Use PR flow.");
        }

        Supplier supplier = findSupplier(request.supplierId(), companyId);

        PurchaseOrder po = new PurchaseOrder();
        po.setCompanyId(companyId);
        po.setPoNumber(platformApi.nextDocumentNumber("PURCHASE_ORDER"));
        po.setSupplierId(supplier.getId());
        po.setPaymentType(request.paymentType());
        po.setCreditDays(request.creditDays());
        po.setOrderDate(request.orderDate());
        po.setExpectedDeliveryDate(request.expectedDeliveryDate());
        po.setNotes(request.notes());
        po.setDirectPurchase(true);
        po.setTotalAmount(total);
        po.setCreatedBy(userId);
        po.setUpdatedBy(userId);

        AtomicInteger lineNum = new AtomicInteger(1);
        for (POLineRequest lr : request.lines()) {
            BigDecimal lineTotal = lr.unitPrice().multiply(lr.quantityOrdered());
            PurchaseOrderLine pol = new PurchaseOrderLine();
            pol.setPurchaseOrder(po);
            pol.setItemId(lr.itemId());
            pol.setQuantityOrdered(lr.quantityOrdered());
            pol.setUnitPrice(lr.unitPrice());
            pol.setLineTotal(lineTotal);
            pol.setUnitOfMeasure(lr.unitOfMeasure());
            pol.setLineNumber(lineNum.getAndIncrement());
            po.getLines().add(pol);
        }

        return toDetailDto(poRepository.save(po), supplier.getName());
    }

    @HasPermission("procurement:approve_po")
    @Transactional
    public PODetailDto issuePO(UUID poId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PurchaseOrder po = findOwned(poId, companyId);

        if (!"draft".equals(po.getStatus())) {
            throw new IllegalStateException("Only draft POs can be issued (current: " + po.getStatus() + ")");
        }

        po.setStatus("issued");
        po.setUpdatedBy(platformApi.getCurrentUserId());
        PurchaseOrder saved = poRepository.save(po);

        eventPublisher.publishEvent(new PurchaseOrderIssuedEvent(
                saved.getId(), saved.getPoNumber(), saved.getSupplierId(),
                saved.getCompanyId(), saved.getTotalAmount(),
                saved.getPaymentType(), saved.getExpectedDeliveryDate()));

        Supplier supplier = findSupplier(saved.getSupplierId(), companyId);
        return toDetailDto(saved, supplier.getName());
    }

    @HasPermission("procurement:create_po")
    @Transactional
    public PODetailDto cancelPO(UUID poId, String reason) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PurchaseOrder po = findOwned(poId, companyId);

        if (!CANCELLABLE.contains(po.getStatus())) {
            throw new IllegalStateException(
                    "PO in status '" + po.getStatus() + "' cannot be cancelled");
        }

        po.setStatus("cancelled");
        po.setNotes(reason);
        po.setUpdatedBy(platformApi.getCurrentUserId());

        Supplier supplier = findSupplier(po.getSupplierId(), companyId);
        return toDetailDto(poRepository.save(po), supplier.getName());
    }

    @Transactional(readOnly = true)
    public PODetailDto getPO(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PurchaseOrder po = findOwned(id, companyId);
        Supplier supplier = findSupplier(po.getSupplierId(), companyId);
        return toDetailDto(po, supplier.getName());
    }

    @Transactional(readOnly = true)
    public Page<POSummaryDto> listPOs(String status, UUID supplierId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();

        Specification<PurchaseOrder> spec =
                (root, query, cb) -> cb.equal(root.get("companyId"), companyId);

        if (status != null && !status.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (supplierId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("supplierId"), supplierId));
        }

        // Build supplier name cache
        return poRepository.findAll(spec, pageable).map(po -> {
            String supplierName = supplierRepository.findById(po.getSupplierId())
                    .map(Supplier::getName).orElse("Unknown");
            return toSummaryDto(po, supplierName);
        });
    }

    // ── event listener ────────────────────────────────────────────────────────────

    @EventListener
    @Transactional
    public void onGoodsReceived(GoodsReceivedEvent event) {
        if (event.poId() == null) return;
        poRepository.findById(event.poId()).ifPresent(po -> {
            Map<UUID, PurchaseOrderLine> linesById = po.getLines().stream()
                    .collect(Collectors.toMap(PurchaseOrderLine::getId, l -> l));

            for (GoodsReceivedEvent.ReceivedLine received : event.lines()) {
                if (received.poLineId() == null) continue;
                PurchaseOrderLine line = linesById.get(received.poLineId());
                if (line != null) {
                    line.setQuantityReceived(
                            line.getQuantityReceived().add(received.qtyReceived()));
                }
            }

            boolean allReceived = po.getLines().stream()
                    .allMatch(l -> l.getQuantityReceived().compareTo(l.getQuantityOrdered()) >= 0);
            boolean anyReceived = po.getLines().stream()
                    .anyMatch(l -> l.getQuantityReceived().compareTo(BigDecimal.ZERO) > 0);

            if (allReceived) {
                po.setStatus("received");
            } else if (anyReceived) {
                po.setStatus("partially_received");
            }

            poRepository.save(po);
            log.info("PO {} updated after goods receipt — status: {}", po.getPoNumber(), po.getStatus());
        });
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private PurchaseOrder findOwned(UUID id, UUID companyId) {
        return poRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Purchase order not found: " + id));
    }

    private PurchaseRequisition findOwnedPR(UUID id, UUID companyId) {
        return prRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Purchase requisition not found: " + id));
    }

    private Supplier findSupplier(UUID id, UUID companyId) {
        Supplier s = supplierRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Supplier not found: " + id));
        if (!s.getCompanyId().equals(companyId)) {
            throw new EntityNotFoundException("Supplier not found: " + id);
        }
        return s;
    }

    private PODetailDto toDetailDto(PurchaseOrder po, String supplierName) {
        List<POLineDto> lineDtos = po.getLines().stream()
                .map(l -> new POLineDto(
                        l.getId(), l.getPrLineId(), l.getItemId(),
                        l.getQuantityOrdered(), l.getQuantityReceived(),
                        l.getUnitPrice(), l.getLineTotal(),
                        l.getUnitOfMeasure(), l.getLineNumber()))
                .toList();

        return new PODetailDto(
                po.getId(), po.getCompanyId(), po.getPoNumber(),
                po.getSupplierId(), supplierName,
                po.getRequisitionId(), po.getQuotationId(),
                po.getPaymentType(), po.getCreditDays(),
                po.getOrderDate(), po.getExpectedDeliveryDate(),
                po.getTotalAmount(), po.isDirectPurchase(),
                po.getStatus(), po.getNotes(),
                po.getCreatedAt(), po.getUpdatedAt(), lineDtos);
    }

    private POSummaryDto toSummaryDto(PurchaseOrder po, String supplierName) {
        return new POSummaryDto(
                po.getId(), po.getPoNumber(), po.getSupplierId(), supplierName,
                po.getTotalAmount(), po.getStatus(), po.isDirectPurchase(),
                po.getOrderDate(), po.getCreatedAt());
    }
}
