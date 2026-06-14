package com.erp.finance.infrastructure;

import com.erp.finance.domain.PettyCashReplenishment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PettyCashReplenishmentRepository extends JpaRepository<PettyCashReplenishment, UUID> {

    List<PettyCashReplenishment> findByFloatIdOrderByRequestedAtDesc(UUID floatId);

    Optional<PettyCashReplenishment> findByCompanyIdAndId(UUID companyId, UUID id);
}
