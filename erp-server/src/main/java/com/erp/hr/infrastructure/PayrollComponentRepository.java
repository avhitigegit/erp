package com.erp.hr.infrastructure;

import com.erp.hr.domain.PayrollComponent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayrollComponentRepository extends JpaRepository<PayrollComponent, UUID> {

    List<PayrollComponent> findByCompanyIdAndStatus(UUID companyId, String status);

    Optional<PayrollComponent> findByCompanyIdAndCode(UUID companyId, String code);
}
