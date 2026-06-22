package com.erp.finance.infrastructure;

import com.erp.finance.domain.BankTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, UUID> {

    Page<BankTransaction> findByCompanyIdAndBankAccountIdOrderByTransactionDateDesc(
            UUID companyId, UUID bankAccountId, Pageable pageable);

    Optional<BankTransaction> findByCompanyIdAndId(UUID companyId, UUID id);

    long countByCompanyIdAndBankAccountIdAndReconciledFalse(UUID companyId, UUID bankAccountId);
}
