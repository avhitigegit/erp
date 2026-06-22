package com.erp.finance.infrastructure;

import com.erp.finance.domain.SupplierPayable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplierPayableRepository extends JpaRepository<SupplierPayable, UUID> {

    List<SupplierPayable> findByCompanyIdAndStatusNotOrderByDueDateAsc(UUID companyId, String status);

    List<SupplierPayable> findByCompanyIdAndSupplierIdAndStatusNot(UUID companyId, UUID supplierId, String status);

    Optional<SupplierPayable> findByCompanyIdAndId(UUID companyId, UUID id);

    Optional<SupplierPayable> findByCompanyIdAndSourceTypeAndSourceId(UUID companyId, String sourceType, UUID sourceId);

    @Query("SELECT sp FROM SupplierPayable sp WHERE sp.companyId = :companyId AND sp.status NOT IN ('paid','voided') ORDER BY sp.dueDate ASC")
    List<SupplierPayable> findOpenPayables(@Param("companyId") UUID companyId);
}
