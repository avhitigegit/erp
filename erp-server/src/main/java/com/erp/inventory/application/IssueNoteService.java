package com.erp.inventory.application;

import com.erp.inventory.ItemsIssuedEvent;
import com.erp.inventory.domain.IssueNote;
import com.erp.inventory.domain.IssueNoteLine;
import com.erp.inventory.infrastructure.IssueNoteRepository;
import com.erp.inventory.infrastructure.StockBalanceRepository;
import com.erp.inventory.web.dto.*;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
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
public class IssueNoteService {

    private final IssueNoteRepository issueNoteRepository;
    private final StockBalanceRepository balanceRepository;
    private final StockLedgerService stockLedgerService;
    private final PlatformApi platformApi;
    private final ApplicationEventPublisher eventPublisher;

    @HasPermission("inventory:issue_items")
    @Transactional
    public IssueNoteDetailDto createIssueNote(CreateIssueNoteRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        IssueNote note = new IssueNote();
        note.setCompanyId(companyId);
        note.setIssueNumber(platformApi.nextDocumentNumber("ISSUE_NOTE"));
        note.setStoreId(request.storeId());
        note.setIssuedToType(request.issuedToType());
        note.setIssuedToId(request.issuedToId());
        note.setIssuedToLabel(request.issuedToLabel());
        note.setPurpose(request.purpose());
        note.setIssuedDate(request.issuedDate());
        note.setCreatedBy(userId);
        note.setUpdatedBy(userId);

        AtomicInteger lineNum = new AtomicInteger(1);
        for (IssueNoteLineRequest lr : request.lines()) {
            IssueNoteLine line = new IssueNoteLine();
            line.setIssueNote(note);
            line.setItemId(lr.itemId());
            line.setQuantity(lr.quantity());
            line.setUnitCost(lr.unitCost());
            line.setLineTotal(lr.unitCost().multiply(lr.quantity()));
            line.setLineNumber(lineNum.getAndIncrement());
            note.getLines().add(line);
        }

        return toDetailDto(issueNoteRepository.save(note));
    }

    @HasPermission("inventory:issue_items")
    @Transactional
    public IssueNoteDetailDto confirmIssue(UUID issueId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();
        IssueNote note = findOwned(issueId, companyId);

        if (!"draft".equals(note.getStatus())) {
            throw new IllegalStateException(
                    "Only draft issue notes can be confirmed (current: " + note.getStatus() + ")");
        }

        // Validate sufficient stock before posting any entries
        for (IssueNoteLine line : note.getLines()) {
            BigDecimal onHand = balanceRepository
                    .findByItemIdAndStoreId(line.getItemId(), note.getStoreId())
                    .map(b -> b.getQtyOnHand())
                    .orElse(BigDecimal.ZERO);
            if (onHand.compareTo(line.getQuantity()) < 0) {
                throw new IllegalStateException(
                        "Insufficient stock for item " + line.getItemId() +
                        ": required " + line.getQuantity() + ", available " + onHand);
            }
        }

        for (IssueNoteLine line : note.getLines()) {
            stockLedgerService.appendEntry(new StockMovement(
                    line.getItemId(), note.getStoreId(), companyId,
                    "ISSUE", note.getId(), line.getId(),
                    BigDecimal.ZERO, line.getQuantity(),
                    line.getUnitCost(), userId, null));
        }

        note.setStatus("issued");
        note.setUpdatedBy(userId);
        IssueNote saved = issueNoteRepository.save(note);

        UUID projectSiteId = "project_site".equals(note.getIssuedToType())
                ? note.getIssuedToId() : null;
        List<ItemsIssuedEvent.IssuedLine> eventLines = saved.getLines().stream()
                .map(l -> new ItemsIssuedEvent.IssuedLine(
                        l.getItemId(), l.getQuantity(), l.getUnitCost()))
                .toList();
        eventPublisher.publishEvent(new ItemsIssuedEvent(
                saved.getId(), saved.getStoreId(), projectSiteId, companyId, eventLines));

        return toDetailDto(saved);
    }

    @HasPermission("inventory:issue_items")
    @Transactional
    public IssueNoteDetailDto voidIssueNote(UUID issueId, String reason) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();
        IssueNote note = findOwned(issueId, companyId);

        if (!"issued".equals(note.getStatus())) {
            throw new IllegalStateException("Only issued notes can be voided");
        }

        for (IssueNoteLine line : note.getLines()) {
            stockLedgerService.appendEntry(new StockMovement(
                    line.getItemId(), note.getStoreId(), companyId,
                    "ISSUE", note.getId(), line.getId(),
                    line.getQuantity(), BigDecimal.ZERO,
                    line.getUnitCost(), userId, "VOID: " + reason));
        }

        note.setStatus("voided");
        note.setUpdatedBy(userId);
        return toDetailDto(issueNoteRepository.save(note));
    }

    @Transactional(readOnly = true)
    public IssueNoteDetailDto getIssueNote(UUID id) {
        return toDetailDto(findOwned(id, platformApi.getCurrentCompanyId()));
    }

    @Transactional(readOnly = true)
    public Page<IssueNoteSummaryDto> listIssueNotes(UUID storeId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Specification<IssueNote> spec =
                (root, query, cb) -> cb.equal(root.get("companyId"), companyId);
        if (storeId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("storeId"), storeId));
        }
        return issueNoteRepository.findAll(spec, pageable).map(this::toSummaryDto);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private IssueNote findOwned(UUID id, UUID companyId) {
        return issueNoteRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Issue note not found: " + id));
    }

    private IssueNoteDetailDto toDetailDto(IssueNote n) {
        List<IssueNoteLineDto> lineDtos = n.getLines().stream()
                .map(l -> new IssueNoteLineDto(l.getId(), l.getItemId(),
                        l.getQuantity(), l.getUnitCost(), l.getLineTotal(), l.getLineNumber()))
                .toList();
        return new IssueNoteDetailDto(n.getId(), n.getCompanyId(), n.getIssueNumber(),
                n.getStoreId(), n.getIssuedToType(), n.getIssuedToId(), n.getIssuedToLabel(),
                n.getPurpose(), n.getIssuedDate(), n.getStatus(),
                n.getCreatedAt(), n.getUpdatedAt(), lineDtos);
    }

    private IssueNoteSummaryDto toSummaryDto(IssueNote n) {
        return new IssueNoteSummaryDto(n.getId(), n.getIssueNumber(), n.getStoreId(),
                n.getIssuedToType(), n.getIssuedToLabel(), n.getIssuedDate(),
                n.getStatus(), n.getCreatedAt());
    }
}
