package com.erp.finance.infrastructure;

import com.erp.finance.domain.PettyCashFloat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PettyCashFloatRepository extends JpaRepository<PettyCashFloat, UUID> {

    List<PettyCashFloat> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);

    Optional<PettyCashFloat> findByCompanyIdAndId(UUID companyId, UUID id);
}
