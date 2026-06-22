package com.erp.hr.infrastructure;

import com.erp.hr.domain.LeaveRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, UUID> {

    Page<LeaveRequest> findByCompanyIdOrderByCreatedAtDesc(UUID companyId, Pageable pageable);

    Page<LeaveRequest> findByCompanyIdAndStatusOrderByCreatedAtDesc(UUID companyId, String status, Pageable pageable);

    List<LeaveRequest> findByEmployeeIdAndStatus(UUID employeeId, String status);

    Optional<LeaveRequest> findByCompanyIdAndId(UUID companyId, UUID id);

    Optional<LeaveRequest> findByApprovalInstanceId(UUID approvalInstanceId);
}
