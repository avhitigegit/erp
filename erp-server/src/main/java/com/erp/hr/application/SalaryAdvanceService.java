package com.erp.hr.application;

import com.erp.hr.domain.Employee;
import com.erp.hr.domain.SalaryAdvance;
import com.erp.hr.infrastructure.EmployeeRepository;
import com.erp.hr.infrastructure.SalaryAdvanceRepository;
import com.erp.hr.web.dto.*;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalaryAdvanceService {

    private final SalaryAdvanceRepository advanceRepository;
    private final EmployeeRepository      employeeRepository;
    private final PlatformApi            platformApi;

    @HasPermission("hr:manage_employees")
    @Transactional
    public SalaryAdvanceDto submitAdvance(SubmitAdvanceRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();

        Employee emp = employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, request.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + request.employeeId()));

        SalaryAdvance advance = new SalaryAdvance();
        advance.setCompanyId(companyId);
        advance.setEmployeeId(request.employeeId());
        advance.setAmount(request.amount());
        advance.setRequestDate(request.requestDate());
        advance.setReason(request.reason());
        advance.setMonthlyDeduction(request.monthlyDeduction());

        SalaryAdvance saved = advanceRepository.save(advance);

        try {
            UUID instanceId = platformApi.initiateApproval(
                    "SALARY_ADVANCE", saved.getId(),
                    "ADV-" + emp.getEmpNumber(), request.amount());
            saved.setApprovalInstanceId(instanceId);
            saved = advanceRepository.save(saved);
        } catch (Exception ex) {
            log.warn("No approval workflow for SALARY_ADVANCE — auto-approving: {}", ex.getMessage());
            saved.setStatus("approved");
            saved.setOutstandingBalance(request.amount());
            saved.setApprovedAt(Instant.now());
            saved = advanceRepository.save(saved);
        }

        log.info("Salary advance {} submitted for employee {}, amount={}", saved.getId(), emp.getEmpNumber(), request.amount());
        return toDto(saved, emp);
    }

    @HasPermission("hr:manage_employees")
    @Transactional(readOnly = true)
    public Page<SalaryAdvanceDto> listAdvances(Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return advanceRepository.findByCompanyIdOrderByCreatedAtDesc(companyId, pageable)
                .map(a -> {
                    Employee emp = employeeRepository.findById(a.getEmployeeId()).orElse(null);
                    return toDto(a, emp);
                });
    }

    @HasPermission("hr:manage_employees")
    @Transactional(readOnly = true)
    public SalaryAdvanceDto getAdvance(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        SalaryAdvance advance = advanceRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Salary advance not found: " + id));
        Employee emp = employeeRepository.findById(advance.getEmployeeId()).orElse(null);
        return toDto(advance, emp);
    }

    @HasPermission("hr:approve_advance")
    @Transactional
    public SalaryAdvanceDto cancelAdvance(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        SalaryAdvance advance = advanceRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Salary advance not found: " + id));
        if (!"pending_approval".equals(advance.getStatus())) {
            throw new IllegalStateException("Only pending advances can be cancelled");
        }
        advance.setStatus("cancelled");
        SalaryAdvance saved = advanceRepository.save(advance);
        Employee emp = employeeRepository.findById(saved.getEmployeeId()).orElse(null);
        return toDto(saved, emp);
    }

    // ── Approval callback ────────────────────────────────────────────────────────

    @Transactional
    public void handleApprovalResult(UUID approvalInstanceId, String decision) {
        advanceRepository.findByApprovalInstanceId(approvalInstanceId).ifPresent(advance -> {
            if ("approved".equals(decision)) {
                advance.setStatus("approved");
                advance.setOutstandingBalance(advance.getAmount());
                advance.setApprovedAt(Instant.now());
            } else {
                advance.setStatus("rejected");
            }
            advanceRepository.save(advance);
        });
    }

    // ── Called by payroll engine to reduce outstanding balance ───────────────────

    @Transactional
    public void reduceOutstandingBalance(UUID employeeId, BigDecimal deduction) {
        advanceRepository.findByEmployeeIdAndStatus(employeeId, "approved").stream()
                .filter(a -> a.getOutstandingBalance().compareTo(BigDecimal.ZERO) > 0)
                .findFirst()
                .ifPresent(a -> {
                    BigDecimal newBalance = a.getOutstandingBalance().subtract(deduction).max(BigDecimal.ZERO);
                    a.setOutstandingBalance(newBalance);
                    advanceRepository.save(a);
                });
    }

    private SalaryAdvanceDto toDto(SalaryAdvance a, Employee emp) {
        String empName = emp != null ? emp.getFirstName() + " " + emp.getLastName() : null;
        return new SalaryAdvanceDto(a.getId(), a.getEmployeeId(), empName,
                a.getAmount(), a.getRequestDate(), a.getReason(),
                a.getStatus(), a.getOutstandingBalance(), a.getMonthlyDeduction(),
                a.getApprovedAt(), a.getCreatedAt());
    }
}
