package com.erp.procurement.application;

import com.erp.inventory.api.InventoryApi;
import com.erp.inventory.api.ItemDto;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import com.erp.procurement.domain.*;
import com.erp.procurement.infrastructure.*;
import com.erp.procurement.web.dto.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuotationService {

    private final QuotationRepository           quotationRepository;
    private final QuotationSelectionRepository  selectionRepository;
    private final PurchaseRequisitionRepository prRepository;
    private final SupplierRepository            supplierRepository;
    private final PlatformApi                   platformApi;
    private final InventoryApi                  inventoryApi;

    @HasPermission("procurement:manage_quotations")
    @Transactional
    public QuotationDto addQuotation(UUID requisitionId, CreateQuotationRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();

        PurchaseRequisition pr = findOwnedPR(requisitionId, companyId);
        if (!"approved".equals(pr.getStatus()) && !"rfq_in_progress".equals(pr.getStatus())) {
            throw new IllegalStateException(
                    "Quotations can only be added to approved PRs (status: " + pr.getStatus() + ")");
        }

        Supplier supplier = findOwnedSupplier(request.supplierId(), companyId);

        Quotation quotation = new Quotation();
        quotation.setCompanyId(companyId);
        quotation.setRequisition(pr);
        quotation.setSupplierId(supplier.getId());
        quotation.setQuoteDate(request.quoteDate());
        quotation.setValidityDate(request.validityDate());
        quotation.setPaymentTerms(request.paymentTerms());
        quotation.setCreditDays(request.creditDays());
        quotation.setNotes(request.notes());
        quotation.setCreatedBy(platformApi.getCurrentUserId());

        Map<UUID, PurchaseRequisitionLine> prLinesById = pr.getLines().stream()
                .collect(Collectors.toMap(PurchaseRequisitionLine::getId, Function.identity()));

        for (QuotationLineRequest lr : request.lines()) {
            if (!prLinesById.containsKey(lr.prLineId())) {
                throw new IllegalArgumentException(
                        "PR line not found: " + lr.prLineId());
            }
            QuotationLine line = new QuotationLine();
            line.setQuotation(quotation);
            line.setPrLineId(lr.prLineId());
            line.setUnitPrice(lr.unitPrice());
            line.setRemarks(lr.remarks());
            quotation.getLines().add(line);
        }

        // Transition PR to rfq_in_progress on first quotation
        if ("approved".equals(pr.getStatus())) {
            pr.setStatus("rfq_in_progress");
            prRepository.save(pr);
        }

        return toDto(quotationRepository.save(quotation), supplier.getName());
    }

    @HasPermission("procurement:manage_quotations")
    @Transactional
    public QuotationDto updateQuotation(UUID quotationId, UpdateQuotationRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Quotation quotation = findOwnedQuotation(quotationId, companyId);
        ensureNoSelection(quotation.getRequisition().getId());

        if (request.quoteDate() != null)    quotation.setQuoteDate(request.quoteDate());
        if (request.validityDate() != null) quotation.setValidityDate(request.validityDate());
        if (request.paymentTerms() != null) quotation.setPaymentTerms(request.paymentTerms());
        if (request.creditDays() != null)   quotation.setCreditDays(request.creditDays());
        if (request.notes() != null)        quotation.setNotes(request.notes());

        if (request.lines() != null && !request.lines().isEmpty()) {
            Map<UUID, PurchaseRequisitionLine> prLinesById = quotation.getRequisition().getLines().stream()
                    .collect(Collectors.toMap(PurchaseRequisitionLine::getId, Function.identity()));

            quotation.getLines().clear();
            for (QuotationLineRequest lr : request.lines()) {
                if (!prLinesById.containsKey(lr.prLineId())) {
                    throw new IllegalArgumentException("PR line not found: " + lr.prLineId());
                }
                QuotationLine line = new QuotationLine();
                line.setQuotation(quotation);
                line.setPrLineId(lr.prLineId());
                line.setUnitPrice(lr.unitPrice());
                line.setRemarks(lr.remarks());
                quotation.getLines().add(line);
            }
        }

        Supplier supplier = findOwnedSupplier(quotation.getSupplierId(), companyId);
        return toDto(quotationRepository.save(quotation), supplier.getName());
    }

    @HasPermission("procurement:manage_quotations")
    @Transactional
    public void deleteQuotation(UUID quotationId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Quotation quotation = findOwnedQuotation(quotationId, companyId);
        ensureNoSelection(quotation.getRequisition().getId());
        quotationRepository.delete(quotation);
    }

    @Transactional(readOnly = true)
    public QuotationComparisonDto getQuotationComparison(UUID requisitionId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PurchaseRequisition pr = findOwnedPR(requisitionId, companyId);

        List<Quotation> quotations = quotationRepository.findByRequisitionId(requisitionId);

        // Build supplier name lookup
        Set<UUID> supplierIds = quotations.stream()
                .map(Quotation::getSupplierId).collect(Collectors.toSet());
        Map<UUID, String> supplierNames = supplierRepository.findAllById(supplierIds).stream()
                .collect(Collectors.toMap(Supplier::getId, Supplier::getName));

        // Build quotation lines grouped by PR line ID, keeping track of which quotation each line belongs to
        Map<UUID, List<QuotationLine>> linesByPrLine = new HashMap<>();
        // Map quotation_line_id → parent quotation for look-up during comparison build
        Map<UUID, Quotation> quotationByLineId = new HashMap<>();
        for (Quotation q : quotations) {
            for (QuotationLine ql : q.getLines()) {
                linesByPrLine.computeIfAbsent(ql.getPrLineId(), k -> new ArrayList<>()).add(ql);
                quotationByLineId.put(ql.getId(), q);
            }
        }

        List<ComparisonLineDto> comparisonLines = pr.getLines().stream().map(prLine -> {
            List<QuotationLine> qlsForLine = linesByPrLine.getOrDefault(prLine.getId(), List.of());

            // Find lowest unit price for this PR line
            BigDecimal lowestPrice = qlsForLine.stream()
                    .map(QuotationLine::getUnitPrice)
                    .filter(Objects::nonNull)
                    .min(BigDecimal::compareTo)
                    .orElse(null);

            List<ComparisonQuotationDto> quotationEntries = qlsForLine.stream().map(ql -> {
                Quotation parentQ = quotationByLineId.get(ql.getId());
                boolean isLowest = lowestPrice != null && ql.getUnitPrice().compareTo(lowestPrice) == 0;
                return new ComparisonQuotationDto(
                        parentQ.getId(),
                        parentQ.getSupplierId(),
                        supplierNames.getOrDefault(parentQ.getSupplierId(), "Unknown"),
                        ql.getUnitPrice(),
                        isLowest,
                        parentQ.getPaymentTerms(),
                        parentQ.getCreditDays());
            }).toList();

            // Resolve item details from inventory
            String itemName = prLine.getItemId() != null
                    ? resolveItemName(prLine.getItemId())
                    : "Unknown";
            String uom = prLine.getUnitOfMeasure();

            return new ComparisonLineDto(
                    prLine.getId(), prLine.getItemId(),
                    itemName, uom, prLine.getQuantity(),
                    quotationEntries);
        }).toList();

        return new QuotationComparisonDto(pr.getId(), pr.getPrNumber(), comparisonLines);
    }

    @HasPermission("procurement:manage_quotations")
    @Transactional
    public void selectQuotation(UUID requisitionId, SelectQuotationRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PurchaseRequisition pr = findOwnedPR(requisitionId, companyId);

        if (selectionRepository.findByRequisitionId(requisitionId).isPresent()) {
            throw new IllegalStateException("A quotation has already been selected for this PR");
        }

        List<Quotation> quotations = quotationRepository.findByRequisitionId(requisitionId);
        if (quotations.isEmpty()) {
            throw new IllegalStateException("No quotations exist for this PR");
        }

        Quotation selected = quotations.stream()
                .filter(q -> q.getId().equals(request.selectedQuotationId()))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                        "Quotation not found in this PR: " + request.selectedQuotationId()));

        // Determine if selected quotation has the lowest total unit price
        boolean isLowest = isLowestQuotation(selected, quotations);

        if (!isLowest && (request.justification() == null || request.justification().isBlank())) {
            throw new IllegalArgumentException(
                    "Justification is required when not selecting the lowest-price quotation");
        }

        QuotationSelection selection = new QuotationSelection();
        selection.setCompanyId(companyId);
        selection.setRequisitionId(requisitionId);
        selection.setSelectedQuotationId(selected.getId());
        selection.setLowestPrice(isLowest);
        selection.setJustification(request.justification());
        selection.setSelectedBy(platformApi.getCurrentUserId());
        selection.setSelectedAt(Instant.now());

        selectionRepository.save(selection);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private PurchaseRequisition findOwnedPR(UUID id, UUID companyId) {
        return prRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Purchase requisition not found: " + id));
    }

    private Supplier findOwnedSupplier(UUID id, UUID companyId) {
        Supplier s = supplierRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Supplier not found: " + id));
        if (!s.getCompanyId().equals(companyId)) {
            throw new EntityNotFoundException("Supplier not found: " + id);
        }
        return s;
    }

    private Quotation findOwnedQuotation(UUID id, UUID companyId) {
        Quotation q = quotationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Quotation not found: " + id));
        if (!q.getCompanyId().equals(companyId)) {
            throw new EntityNotFoundException("Quotation not found: " + id);
        }
        return q;
    }

    private void ensureNoSelection(UUID requisitionId) {
        if (selectionRepository.findByRequisitionId(requisitionId).isPresent()) {
            throw new IllegalStateException(
                    "Cannot modify quotation — a selection has already been made for this PR");
        }
    }

    private boolean isLowestQuotation(Quotation selected, List<Quotation> all) {
        BigDecimal selectedTotal = selected.getLines().stream()
                .map(QuotationLine::getUnitPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return all.stream()
                .filter(q -> !q.getId().equals(selected.getId()))
                .map(q -> q.getLines().stream()
                        .map(QuotationLine::getUnitPrice)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                .allMatch(total -> selectedTotal.compareTo(total) <= 0);
    }

    private String resolveItemName(UUID itemId) {
        try {
            ItemDto item = inventoryApi.getItem(itemId);
            return item != null ? item.name() : "Unknown";
        } catch (Exception e) {
            return "Unknown";
        }
    }

    private QuotationDto toDto(Quotation q, String supplierName) {
        List<QuotationLineDto> lineDtos = q.getLines().stream()
                .map(l -> new QuotationLineDto(l.getId(), l.getPrLineId(), l.getUnitPrice(), l.getRemarks()))
                .toList();

        return new QuotationDto(
                q.getId(), q.getCompanyId(), q.getRequisition().getId(),
                q.getSupplierId(), supplierName,
                q.getQuoteDate(), q.getValidityDate(),
                q.getPaymentTerms(), q.getCreditDays(),
                q.getNotes(), q.getStatus(), q.getCreatedAt(), lineDtos);
    }
}
