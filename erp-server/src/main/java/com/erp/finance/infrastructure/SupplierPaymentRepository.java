package com.erp.finance.infrastructure;

import com.erp.finance.domain.SupplierPayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SupplierPaymentRepository extends JpaRepository<SupplierPayment, UUID> {

    Page<SupplierPayment> findByCompanyIdOrderByPaymentDateDesc(UUID companyId, Pageable pageable);

    Page<SupplierPayment> findByCompanyIdAndSupplierIdOrderByPaymentDateDesc(UUID companyId, UUID supplierId, Pageable pageable);

    Optional<SupplierPayment> findByCompanyIdAndId(UUID companyId, UUID id);
}
