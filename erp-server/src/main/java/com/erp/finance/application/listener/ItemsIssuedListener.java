package com.erp.finance.application.listener;

import com.erp.finance.api.PostJournalRequest;
import com.erp.finance.application.JournalService;
import com.erp.finance.infrastructure.ChartOfAccountRepository;
import com.erp.inventory.ItemsIssuedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ItemsIssuedListener {

    private final JournalService journalService;
    private final ChartOfAccountRepository accountRepository;

    @ApplicationModuleListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(ItemsIssuedEvent event) {
        UUID companyId = event.companyId();

        BigDecimal totalCost = event.lines().stream()
                .map(l -> l.qty().multiply(l.unitCost()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalCost.compareTo(BigDecimal.ZERO) == 0) {
            log.warn("ItemsIssuedEvent for issue {} has zero cost — skipping journal", event.issueId());
            return;
        }

        UUID siteOpsExpenseId = resolveAccount("5400", companyId);  // Site Operations Expense
        UUID inventoryStockId  = resolveAccount("1200", companyId);  // Inventory Stock

        String description = "Items issued to site/project — issue " + event.issueId();

        PostJournalRequest request = new PostJournalRequest(
                companyId,
                null,  // system-posted
                "ISSUE",
                event.issueId(),
                description,
                LocalDate.now(),
                List.of(
                        new PostJournalRequest.Line(
                                siteOpsExpenseId,
                                totalCost, BigDecimal.ZERO,
                                event.projectSiteId(), null, null,
                                description),
                        new PostJournalRequest.Line(
                                inventoryStockId,
                                BigDecimal.ZERO, totalCost,
                                null, null, null,
                                description)
                )
        );

        journalService.post(request);
        log.info("Finance: journal posted for issue {} — site cost allocation, amount={}", event.issueId(), totalCost);
    }

    private UUID resolveAccount(String code, UUID companyId) {
        return accountRepository.findByCompanyIdAndCode(companyId, code)
                .orElseThrow(() -> new IllegalStateException("System account " + code + " not found for company " + companyId))
                .getId();
    }
}
