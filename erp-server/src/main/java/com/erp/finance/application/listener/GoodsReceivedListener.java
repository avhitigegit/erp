package com.erp.finance.application.listener;

import com.erp.finance.api.PostJournalRequest;
import com.erp.finance.application.JournalService;
import com.erp.finance.infrastructure.ChartOfAccountRepository;
import com.erp.inventory.api.GoodsReceivedEvent;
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
public class GoodsReceivedListener {

    private final JournalService journalService;
    private final ChartOfAccountRepository accountRepository;

    @ApplicationModuleListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(GoodsReceivedEvent event) {
        UUID companyId = event.companyId();
        BigDecimal total = event.totalAmount();

        if (total == null || total.compareTo(BigDecimal.ZERO) == 0) {
            log.warn("GoodsReceivedEvent for GRN {} has zero/null amount — skipping journal", event.grnNumber());
            return;
        }

        UUID procurementExpenseId = resolveAccount("5100", companyId);

        // credit side depends on payment type
        boolean isCash = "cash".equalsIgnoreCase(event.paymentType());
        UUID creditAccountId = isCash
                ? resolveAccount("1100", companyId)   // Cash in Hand
                : resolveAccount("2100", companyId);  // Accounts Payable (Suppliers)

        String sourceType = "GRN";
        String description = isCash
                ? "Goods received (cash) — " + event.grnNumber()
                : "Goods received (credit) — " + event.grnNumber();

        PostJournalRequest request = new PostJournalRequest(
                companyId,
                null,  // system-posted
                sourceType,
                event.grnId(),
                description,
                LocalDate.now(),
                List.of(
                        new PostJournalRequest.Line(
                                procurementExpenseId,
                                total, BigDecimal.ZERO,
                                null, event.supplierId(), null,
                                description),
                        new PostJournalRequest.Line(
                                creditAccountId,
                                BigDecimal.ZERO, total,
                                null, event.supplierId(), null,
                                description)
                )
        );

        journalService.post(request);
        log.info("Finance: journal posted for GRN {} ({}), amount={}", event.grnNumber(), event.paymentType(), total);
    }

    private UUID resolveAccount(String code, UUID companyId) {
        return accountRepository.findByCompanyIdAndCode(companyId, code)
                .orElseThrow(() -> new IllegalStateException("System account " + code + " not found for company " + companyId))
                .getId();
    }
}
