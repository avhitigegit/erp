package com.erp.finance.infrastructure;

import com.erp.finance.domain.ChartOfAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChartOfAccountRepository extends JpaRepository<ChartOfAccount, UUID> {

    List<ChartOfAccount> findByCompanyIdOrderByCodeAsc(UUID companyId);

    Optional<ChartOfAccount> findByCompanyIdAndId(UUID companyId, UUID id);

    Optional<ChartOfAccount> findByCompanyIdAndCode(UUID companyId, String code);

    boolean existsByCompanyIdAndCode(UUID companyId, String code);
}
