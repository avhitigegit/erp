package com.erp.hr.infrastructure;

import com.erp.hr.domain.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, UUID> {

    List<LeaveType> findByCompanyId(UUID companyId);

    Optional<LeaveType> findByCompanyIdAndCode(UUID companyId, String code);

    Optional<LeaveType> findByCompanyIdAndId(UUID companyId, UUID id);
}
