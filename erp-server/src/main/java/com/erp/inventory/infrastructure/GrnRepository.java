package com.erp.inventory.infrastructure;

import com.erp.inventory.domain.Grn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface GrnRepository extends JpaRepository<Grn, UUID>,
        JpaSpecificationExecutor<Grn> {

    Optional<Grn> findByCompanyIdAndId(UUID companyId, UUID id);
}
