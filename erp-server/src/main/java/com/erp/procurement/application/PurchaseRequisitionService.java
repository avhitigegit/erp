package com.erp.procurement.application;

import com.erp.platform.api.ApprovalCompletedEvent;
import com.erp.platform.api.ApprovalRejectedEvent;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import com.erp.procurement.RequisitionApprovedEvent;
import com.erp.procurement.domain.PurchaseRequisition;
import com.erp.procurement.domain.PurchaseRequisitionLine;
import com.erp.procurement.infrastructure.PurchaseRequisitionRepository;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class PurchaseRequisitionService {

    private static final String DOC_TYPE = "PURCHASE_REQUISITION";
    private static final Set<String> CANCELLABLE = Set.of("draft", "pending_approval");

    private final PurchaseRequisitionRepository prRepository;
    private final PlatformApi platformApi;
    private final ApplicationEventPublisher eventPublisher;

    @HasPermission("procurement:create_pr")
    @Transactional
    public PRDetailDto createPR(CreatePRRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        PurchaseRequisition pr = new PurchaseRequisition();
        pr.setCompanyId(companyId);
        pr.setPrNumber(platformApi.nextDocumentNumber(DOC_TYPE));
        pr.setRequesterId(userId);
        pr.setProjectSiteId(request.projectSiteId());
        pr.setNeededBy(request.neededBy());
        pr.setPurpose(request.purpose());
        pr.setNotes(request.notes());
        pr.setCreatedBy(userId);
        pr.setUpdatedBy(userId);

        AtomicInteger lineNum = new AtomicInteger(1);
        for (PRLineRequest lr : request.lines()) {
            pr.getLines().add(buildLine(pr, lr, lineNum.getAndIncrement()));
        }

        return toDetailDto(prRepository.save(pr));
    }

    @HasPermission("procurement:create_pr")
    @Transactional
    public PRDetailDto submitForApproval(UUID prId) {
        PurchaseRequisition pr = findOwned(prId);

        if (!"draft".equals(pr.getStatus())) {
            throw new IllegalStateException("Only draft PRs can be submitted for approval");
        }

        BigDecimal totalAmount = pr.getLines().stream()
                .filter(l -> l.getEstimatedUnitPrice() != null)
                .map(l -> l.getEstimatedUnitPrice().multiply(l.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        UUID approvalInstanceId = platformApi.initiateApproval(
                DOC_TYPE, pr.getId(), pr.getPrNumber(), totalAmount);

        pr.setApprovalInstanceId(approvalInstanceId);
        pr.setStatus("pending_approval");
        pr.setUpdatedBy(platformApi.getCurrentUserId());

        return toDetailDto(prRepository.save(pr));
    }

    @HasPermission("procurement:create_pr")
    @Transactional
    public PRDetailDto cancelPR(UUID prId, String reason) {
        PurchaseRequisition pr = findOwned(prId);

        if (!CANCELLABLE.contains(pr.getStatus())) {
            throw new IllegalStateException(
                    "PR in status '" + pr.getStatus() + "' cannot be cancelled");
        }

        pr.setStatus("cancelled");
        pr.setNotes(reason);
        pr.setUpdatedBy(platformApi.getCurrentUserId());

        return toDetailDto(prRepository.save(pr));
    }

    @Transactional(readOnly = true)
    public PRDetailDto getPR(UUID prId) {
        return toDetailDto(findOwned(prId));
    }

    @Transactional(readOnly = true)
    public Page<PRSummaryDto> listPRs(String status, UUID projectSiteId,
                                       UUID requesterId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();

        Specification<PurchaseRequisition> spec =
                (root, query, cb) -> cb.equal(root.get("companyId"), companyId);

        if (status != null && !status.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (projectSiteId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("projectSiteId"), projectSiteId));
        }
        if (requesterId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("requesterId"), requesterId));
        }

        return prRepository.findAll(spec, pageable).map(this::toSummaryDto);
    }

    @HasPermission("procurement:create_pr")
    @Transactional
    public PRDetailDto updatePRLines(UUID prId, List<PRLineRequest> lines) {
        PurchaseRequisition pr = findOwned(prId);

        if (!"draft".equals(pr.getStatus())) {
            throw new IllegalStateException("Lines can only be updated on draft PRs");
        }

        pr.getLines().clear();
        AtomicInteger lineNum = new AtomicInteger(1);
        for (PRLineRequest lr : lines) {
            pr.getLines().add(buildLine(pr, lr, lineNum.getAndIncrement()));
        }
        pr.setUpdatedBy(platformApi.getCurrentUserId());

        return toDetailDto(prRepository.save(pr));
    }

    // ── event listeners ──────────────────────────────────────────────────────────

    @EventListener
    @Transactional
    public void onApprovalCompleted(ApprovalCompletedEvent event) {
        if (!DOC_TYPE.equals(event.documentType())) return;

        prRepository.findById(event.documentId()).ifPresent(pr -> {
            pr.setStatus("approved");
            prRepository.save(pr);
            eventPublisher.publishEvent(
                    new RequisitionApprovedEvent(pr.getId(), pr.getPrNumber(), pr.getCompanyId()));
            log.info("PR {} approved", pr.getPrNumber());
        });
    }

    @EventListener
    @Transactional
    public void onApprovalRejected(ApprovalRejectedEvent event) {
        if (!DOC_TYPE.equals(event.documentType())) return;

        prRepository.findById(event.documentId()).ifPresent(pr -> {
            pr.setStatus("rejected");
            prRepository.save(pr);
            log.info("PR {} rejected", pr.getPrNumber());
        });
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private PurchaseRequisition findOwned(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return prRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Purchase requisition not found: " + id));
    }

    private PurchaseRequisitionLine buildLine(PurchaseRequisition pr, PRLineRequest req, int lineNumber) {
        PurchaseRequisitionLine line = new PurchaseRequisitionLine();
        line.setRequisition(pr);
        line.setItemId(req.itemId());
        line.setQuantity(req.quantity());
        line.setUnitOfMeasure(req.unitOfMeasure());
        line.setEstimatedUnitPrice(req.estimatedUnitPrice());
        line.setNotes(req.notes());
        line.setLineNumber(lineNumber);
        return line;
    }

    private PRDetailDto toDetailDto(PurchaseRequisition pr) {
        List<PRLineDetailDto> lineDtos = pr.getLines().stream()
                .map(l -> new PRLineDetailDto(
                        l.getId(), l.getItemId(), l.getQuantity(),
                        l.getUnitOfMeasure(), l.getEstimatedUnitPrice(),
                        l.getNotes(), l.getLineNumber()))
                .toList();

        return new PRDetailDto(
                pr.getId(), pr.getCompanyId(), pr.getPrNumber(),
                pr.getRequesterId(), pr.getProjectSiteId(),
                pr.getNeededBy(), pr.getPurpose(), pr.getStatus(),
                pr.getApprovalInstanceId(), pr.getNotes(),
                pr.getCreatedAt(), pr.getUpdatedAt(), lineDtos);
    }

    private PRSummaryDto toSummaryDto(PurchaseRequisition pr) {
        return new PRSummaryDto(
                pr.getId(), pr.getPrNumber(), pr.getRequesterId(),
                pr.getProjectSiteId(), pr.getNeededBy(),
                pr.getPurpose(), pr.getStatus(), pr.getCreatedAt());
    }
}
