package com.erp.procurement.infrastructure;

import com.erp.procurement.domain.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

public interface SupplierRepository extends JpaRepository<Supplier, UUID>,
        JpaSpecificationExecutor<Supplier> {

    Optional<Supplier> findByCompanyIdAndCode(UUID companyId, String code);

    Page<Supplier> findByCompanyId(UUID companyId, Pageable pageable);

    Page<Supplier> findByCompanyIdAndStatus(UUID companyId, String status, Pageable pageable);
}
