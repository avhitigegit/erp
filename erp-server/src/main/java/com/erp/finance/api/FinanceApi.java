package com.erp.finance.api;

import java.util.UUID;

public interface FinanceApi {

    void postJournal(PostJournalRequest request);

    FinancialPeriodDto getCurrentPeriod(UUID companyId);

    UUID getAccountId(String accountCode, UUID companyId);
}
