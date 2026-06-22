package com.erp.finance.application.listener;

import com.erp.finance.api.PostJournalRequest;
import com.erp.finance.application.JournalService;
import com.erp.finance.domain.JournalEntry;
import com.erp.finance.infrastructure.ChartOfAccountRepository;
import com.erp.hr.api.PayrollRunPostedEvent;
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

/**
 * Auto-posts the payroll journal when a payroll run is posted.
 *
 * Journal:
 *   DR 5300 Payroll Expense = totalGross + totalEpfEmployer + totalEtf
 *   CR 2200 EPF Payable     = totalEpfEmployee + totalEpfEmployer
 *   CR 2210 ETF Payable     = totalEtf
 *   CR 1110 Bank Account    = totalGross - totalEpfEmployee  (net pay, before advance deductions)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PayrollFinanceListener {

    private final JournalService           journalService;
    private final ChartOfAccountRepository accountRepository;

    @ApplicationModuleListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(PayrollRunPostedEvent event) {
        UUID companyId = event.companyId();

        BigDecimal totalGross       = event.totalGross();
        BigDecimal totalEpfEmployee = event.totalEpfEmployee();
        BigDecimal totalEpfEmployer = event.totalEpfEmployer();
        BigDecimal totalEtf         = event.totalEtf();
        BigDecimal totalNetPay      = event.totalNetPay();

        if (totalGross == null || totalGross.compareTo(BigDecimal.ZERO) == 0) {
            log.warn("PayrollRunPostedEvent for run {} has zero gross — skipping journal", event.runId());
            return;
        }

        // Total employer cost = employee gross + employer EPF + ETF
        BigDecimal totalCost = totalGross
                .add(totalEpfEmployer != null ? totalEpfEmployer : BigDecimal.ZERO)
                .add(totalEtf        != null ? totalEtf        : BigDecimal.ZERO);

        BigDecimal totalEpf = (totalEpfEmployee != null ? totalEpfEmployee : BigDecimal.ZERO)
                .add(totalEpfEmployer != null ? totalEpfEmployer : BigDecimal.ZERO);

        UUID payrollExpenseId = resolveAccount("5300", companyId);
        UUID epfPayableId     = resolveAccount("2200", companyId);
        UUID etfPayableId     = resolveAccount("2210", companyId);
        UUID bankAccountId    = resolveAccount("1110", companyId);

        LocalDate entryDate = LocalDate.of(event.periodYear(), event.periodMonth(),
                LocalDate.of(event.periodYear(), event.periodMonth(), 1)
                        .lengthOfMonth());

        String desc = "Payroll run %d/%02d".formatted(event.periodYear(), event.periodMonth());

        PostJournalRequest request = new PostJournalRequest(
                companyId, event.postedBy(), "PAYROLL", event.runId(),
                desc, entryDate,
                List.of(
                        new PostJournalRequest.Line(payrollExpenseId, totalCost, BigDecimal.ZERO,
                                null, null, null, desc + " — payroll expense"),
                        new PostJournalRequest.Line(epfPayableId, BigDecimal.ZERO, totalEpf,
                                null, null, null, desc + " — EPF payable"),
                        new PostJournalRequest.Line(etfPayableId, BigDecimal.ZERO,
                                totalEtf != null ? totalEtf : BigDecimal.ZERO,
                                null, null, null, desc + " — ETF payable"),
                        new PostJournalRequest.Line(bankAccountId, BigDecimal.ZERO,
                                totalNetPay != null ? totalNetPay : BigDecimal.ZERO,
                                null, null, null, desc + " — net pay to employees")
                )
        );

        JournalEntry entry = journalService.post(request);
        log.info("Finance: payroll journal {} posted for run {} period={}/{}, cost={}",
                entry.getEntryNumber(), event.runId(), event.periodYear(), event.periodMonth(), totalCost);
    }

    private UUID resolveAccount(String code, UUID companyId) {
        return accountRepository.findByCompanyIdAndCode(companyId, code)
                .orElseThrow(() -> new IllegalStateException(
                        "System account " + code + " not found for company " + companyId))
                .getId();
    }
}
