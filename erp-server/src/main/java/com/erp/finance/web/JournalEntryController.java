package com.erp.finance.web;

import com.erp.finance.application.JournalService;
import com.erp.finance.domain.JournalEntry;
import com.erp.finance.domain.JournalLine;
import com.erp.finance.web.dto.JournalEntryDto;
import com.erp.finance.web.dto.JournalLineDto;
import com.erp.finance.web.dto.TrialBalanceLineDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/finance/journals")
@RequiredArgsConstructor
public class JournalEntryController {

    private final JournalService journalService;

    @GetMapping
    public List<JournalEntryDto> listBySourceId(@RequestParam UUID sourceId) {
        return journalService.listBySourceId(sourceId).stream().map(this::toDto).toList();
    }

    @GetMapping("/{id}")
    public JournalEntryDto getById(@PathVariable UUID id) {
        return toDto(journalService.getById(id));
    }

    @GetMapping("/trial-balance")
    public List<TrialBalanceLineDto> trialBalance(@RequestParam int year, @RequestParam int month) {
        return journalService.getTrialBalance(year, month);
    }

    @PostMapping("/{id}/reverse")
    public JournalEntryDto reverse(@PathVariable UUID id, @RequestBody String reason) {
        return toDto(journalService.reverse(id, reason));
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private JournalEntryDto toDto(JournalEntry e) {
        List<JournalLineDto> lines = e.getLines().stream().map(this::toLineDto).toList();
        return new JournalEntryDto(e.getId(), e.getCompanyId(), e.getEntryNumber(),
                e.getEntryDate(), e.getSourceType(), e.getSourceId(), e.getDescription(),
                e.getPeriodId(), e.getPostedBy(), e.getPostedAt(), e.isReversed(),
                e.getReversalOf(), lines);
    }

    private JournalLineDto toLineDto(JournalLine l) {
        return new JournalLineDto(l.getId(), l.getAccountId(), l.getDebit(), l.getCredit(),
                l.getProjectSiteId(), l.getSupplierId(), l.getEmployeeId(),
                l.getDescription(), l.getLineNumber());
    }
}
