package com.erp.finance.infrastructure;

import com.erp.finance.domain.JournalEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {

    Optional<JournalEntry> findByCompanyIdAndId(UUID companyId, UUID id);

    List<JournalEntry> findByCompanyIdAndSourceId(UUID companyId, UUID sourceId);

    List<JournalEntry> findByCompanyIdAndPeriodIdOrderByEntryDateAscEntryNumberAsc(
            UUID companyId, UUID periodId);

    @Query(nativeQuery = true, value = """
            SELECT coa.code       AS code,
                   coa.name       AS name,
                   coa.account_type AS accountType,
                   COALESCE(SUM(jl.debit),  0) AS totalDebit,
                   COALESCE(SUM(jl.credit), 0) AS totalCredit
            FROM finance.journal_line jl
            JOIN finance.journal_entry je ON je.id = jl.entry_id
            JOIN finance.chart_of_account coa ON coa.id = jl.account_id
            WHERE je.company_id = :companyId
              AND je.period_id  = :periodId
            GROUP BY coa.code, coa.name, coa.account_type
            ORDER BY coa.code
            """)
    List<TrialBalanceRow> getTrialBalance(@Param("companyId") UUID companyId,
                                          @Param("periodId") UUID periodId);

    interface TrialBalanceRow {
        String getCode();
        String getName();
        String getAccountType();
        java.math.BigDecimal getTotalDebit();
        java.math.BigDecimal getTotalCredit();
    }
}
