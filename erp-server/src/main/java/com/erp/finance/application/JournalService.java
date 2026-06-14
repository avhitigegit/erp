package com.erp.finance.application;

import com.erp.finance.api.PostJournalRequest;
import com.erp.finance.domain.FinancialPeriod;
import com.erp.finance.domain.JournalEntry;
import com.erp.finance.domain.JournalLine;
import com.erp.finance.infrastructure.JournalEntryRepository;
import com.erp.finance.web.dto.TrialBalanceLineDto;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class JournalService {

    private final JournalEntryRepository journalEntryRepository;
    private final FinancialPeriodService periodService;
    private final PlatformApi platformApi;

    @Transactional
    public JournalEntry post(PostJournalRequest request) {
        // Validate balanced entry
        BigDecimal totalDebit  = request.lines().stream()
                .map(l -> l.debit()  != null ? l.debit()  : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCredit = request.lines().stream()
                .map(l -> l.credit() != null ? l.credit() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalDebit.compareTo(totalCredit) != 0) {
            throw new IllegalArgumentException(
                    "Journal entry is not balanced: debits=" + totalDebit +
                    ", credits=" + totalCredit);
        }

        // Validate period open and get/create it
        periodService.validatePeriodOpen(request.companyId(), request.entryDate());
        FinancialPeriod period = periodService.getOrCreatePeriod(
                request.companyId(),
                request.entryDate().getYear(),
                request.entryDate().getMonthValue());

        String entryNumber = platformApi.nextDocumentNumber("JOURNAL_ENTRY", request.companyId());

        JournalEntry entry = new JournalEntry();
        entry.setCompanyId(request.companyId());
        entry.setEntryNumber(entryNumber);
        entry.setEntryDate(request.entryDate());
        entry.setSourceType(request.sourceType());
        entry.setSourceId(request.sourceId());
        entry.setDescription(request.description());
        entry.setPeriodId(period.getId());
        entry.setPostedBy(request.postedBy());
        entry.setPostedAt(Instant.now());

        AtomicInteger lineNum = new AtomicInteger(1);
        for (PostJournalRequest.Line lr : request.lines()) {
            JournalLine line = new JournalLine();
            line.setEntry(entry);
            line.setAccountId(lr.accountId());
            line.setDebit(lr.debit()  != null ? lr.debit()  : BigDecimal.ZERO);
            line.setCredit(lr.credit() != null ? lr.credit() : BigDecimal.ZERO);
            line.setProjectSiteId(lr.projectSiteId());
            line.setSupplierId(lr.supplierId());
            line.setEmployeeId(lr.employeeId());
            line.setDescription(lr.description());
            line.setLineNumber(lineNum.getAndIncrement());
            entry.getLines().add(line);
        }

        JournalEntry saved = journalEntryRepository.save(entry);
        log.info("Journal entry {} posted ({} lines)", saved.getEntryNumber(), saved.getLines().size());
        return saved;
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public JournalEntry reverse(UUID entryId, String reason) {
        UUID companyId = platformApi.getCurrentCompanyId();
        JournalEntry original = journalEntryRepository.findByCompanyIdAndId(companyId, entryId)
                .orElseThrow(() -> new EntityNotFoundException("Journal entry not found: " + entryId));

        if (original.isReversed()) {
            throw new IllegalStateException("Entry is already reversed");
        }

        List<PostJournalRequest.Line> reversalLines = original.getLines().stream()
                .map(l -> new PostJournalRequest.Line(
                        l.getAccountId(),
                        l.getCredit(), l.getDebit(),   // swap DR ↔ CR
                        l.getProjectSiteId(), l.getSupplierId(), l.getEmployeeId(),
                        l.getDescription() != null ? "REVERSAL: " + l.getDescription() : "REVERSAL"))
                .toList();

        PostJournalRequest reversalReq = new PostJournalRequest(
                companyId, platformApi.getCurrentUserId(),
                original.getSourceType(), original.getSourceId(),
                "REVERSAL: " + reason,
                LocalDate.now(), reversalLines);

        JournalEntry reversal = post(reversalReq);
        reversal.setReversalOf(original.getId());
        original.setReversed(true);

        journalEntryRepository.save(original);
        return journalEntryRepository.save(reversal);
    }

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public List<TrialBalanceLineDto> getTrialBalance(int year, int month) {
        UUID companyId = platformApi.getCurrentCompanyId();
        FinancialPeriod period = periodService.getOrCreatePeriod(companyId, year, month);
        return journalEntryRepository.getTrialBalance(companyId, period.getId())
                .stream()
                .map(row -> new TrialBalanceLineDto(
                        row.getCode(), row.getName(), row.getAccountType(),
                        row.getTotalDebit(), row.getTotalCredit(),
                        row.getTotalDebit().subtract(row.getTotalCredit())))
                .toList();
    }

    /** Internal reversal for use within the finance module — no permission guard. */
    @Transactional
    public JournalEntry reverseInternal(UUID entryId, String reason, UUID companyId, UUID postedBy) {
        JournalEntry original = journalEntryRepository.findByCompanyIdAndId(companyId, entryId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Journal entry not found: " + entryId));

        if (original.isReversed()) {
            throw new IllegalStateException("Entry is already reversed");
        }

        List<PostJournalRequest.Line> reversalLines = original.getLines().stream()
                .map(l -> new PostJournalRequest.Line(
                        l.getAccountId(),
                        l.getCredit(), l.getDebit(),
                        l.getProjectSiteId(), l.getSupplierId(), l.getEmployeeId(),
                        l.getDescription() != null ? "REVERSAL: " + l.getDescription() : "REVERSAL"))
                .toList();

        PostJournalRequest reversalReq = new PostJournalRequest(
                companyId, postedBy,
                original.getSourceType(), original.getSourceId(),
                "REVERSAL: " + reason,
                LocalDate.now(), reversalLines);

        JournalEntry reversal = post(reversalReq);
        reversal.setReversalOf(original.getId());
        original.setReversed(true);

        journalEntryRepository.save(original);
        return journalEntryRepository.save(reversal);
    }

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public List<JournalEntry> listBySourceId(UUID sourceId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return journalEntryRepository.findByCompanyIdAndSourceId(companyId, sourceId);
    }

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public JournalEntry getById(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return journalEntryRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Journal entry not found: " + id));
    }
}
