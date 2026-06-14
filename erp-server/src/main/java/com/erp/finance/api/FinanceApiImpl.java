package com.erp.finance.api;

import com.erp.finance.application.FinancialPeriodService;
import com.erp.finance.application.JournalService;
import com.erp.finance.infrastructure.ChartOfAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
class FinanceApiImpl implements FinanceApi {

    private final JournalService journalService;
    private final FinancialPeriodService periodService;
    private final ChartOfAccountRepository accountRepository;

    @Override
    public void postJournal(PostJournalRequest request) {
        journalService.post(request);
    }

    @Override
    public FinancialPeriodDto getCurrentPeriod(UUID companyId) {
        return periodService.getCurrentOpenPeriod(companyId);
    }

    @Override
    public UUID getAccountId(String accountCode, UUID companyId) {
        return accountRepository.findByCompanyIdAndCode(companyId, accountCode)
                .map(a -> a.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Account not found for code: " + accountCode));
    }
}
