package com.erp.hr.infrastructure;

import com.erp.hr.domain.LeaveEntitlement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaveEntitlementRepository extends JpaRepository<LeaveEntitlement, UUID> {

    List<LeaveEntitlement> findByEmployeeIdAndYear(UUID employeeId, int year);

    Optional<LeaveEntitlement> findByEmployeeIdAndLeaveTypeIdAndYear(UUID employeeId, UUID leaveTypeId, int year);
}
