package com.erp.hr.infrastructure;

import com.erp.hr.domain.PayslipLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PayslipLineRepository extends JpaRepository<PayslipLine, UUID> {

    List<PayslipLine> findByPayslipIdOrderByLineNumber(UUID payslipId);
}
