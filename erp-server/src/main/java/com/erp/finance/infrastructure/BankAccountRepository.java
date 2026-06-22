package com.erp.finance.infrastructure;

import com.erp.finance.domain.BankAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BankAccountRepository extends JpaRepository<BankAccount, UUID> {

    List<BankAccount> findByCompanyIdAndActiveTrue(UUID companyId);

    List<BankAccount> findByCompanyId(UUID companyId);

    Optional<BankAccount> findByCompanyIdAndId(UUID companyId, UUID id);
}
