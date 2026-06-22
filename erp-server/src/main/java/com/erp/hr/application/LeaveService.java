package com.erp.hr.application;

import com.erp.hr.domain.Employee;
import com.erp.hr.domain.LeaveEntitlement;
import com.erp.hr.domain.LeaveRequest;
import com.erp.hr.domain.LeaveType;
import com.erp.hr.infrastructure.EmployeeRepository;
import com.erp.hr.infrastructure.LeaveEntitlementRepository;
import com.erp.hr.infrastructure.LeaveRequestRepository;
import com.erp.hr.infrastructure.LeaveTypeRepository;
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
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveService {

    private final LeaveTypeRepository        leaveTypeRepository;
    private final LeaveEntitlementRepository entitlementRepository;
    private final LeaveRequestRepository     requestRepository;
    private final EmployeeRepository         employeeRepository;
    private final PlatformApi               platformApi;

    // ── Leave types ──────────────────────────────────────────────────────────────

    @HasPermission("hr:manage_leave")
    @Transactional(readOnly = true)
    public List<LeaveTypeDto> listLeaveTypes() {
        UUID companyId = platformApi.getCurrentCompanyId();
        return leaveTypeRepository.findByCompanyId(companyId).stream()
                .map(this::toLeaveTypeDto).toList();
    }

    // ── Entitlements ─────────────────────────────────────────────────────────────

    @HasPermission("hr:manage_leave")
    @Transactional
    public void grantYearlyEntitlements(UUID employeeId, int year) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Employee emp = employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeId));

        List<LeaveType> types = leaveTypeRepository.findByCompanyId(companyId);
        for (LeaveType lt : types) {
            if (entitlementRepository.findByEmployeeIdAndLeaveTypeIdAndYear(employeeId, lt.getId(), year).isEmpty()) {
                LeaveEntitlement ent = new LeaveEntitlement();
                ent.setEmployeeId(employeeId);
                ent.setLeaveTypeId(lt.getId());
                ent.setYear(year);
                ent.setEntitledDays(BigDecimal.valueOf(lt.getDaysPerYear()));
                entitlementRepository.save(ent);
            }
        }
        log.info("Leave entitlements granted for employee {} year {}", emp.getEmpNumber(), year);
    }

    @HasPermission("hr:manage_leave")
    @Transactional(readOnly = true)
    public List<LeaveBalanceDto> getLeaveBalance(UUID employeeId, int year) {
        UUID companyId = platformApi.getCurrentCompanyId();
        employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeId));

        return entitlementRepository.findByEmployeeIdAndYear(employeeId, year).stream()
                .map(ent -> {
                    LeaveType lt = leaveTypeRepository.findById(ent.getLeaveTypeId())
                            .orElseThrow();
                    BigDecimal remaining = ent.getEntitledDays().subtract(ent.getUsedDays());
                    return new LeaveBalanceDto(lt.getId(), lt.getCode(), lt.getName(),
                            year, ent.getEntitledDays(), ent.getUsedDays(), remaining);
                }).toList();
    }

    // ── Leave requests ───────────────────────────────────────────────────────────

    @HasPermission("hr:manage_leave")
    @Transactional
    public LeaveRequestDto submitLeaveRequest(SubmitLeaveRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();

        Employee emp = employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, request.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + request.employeeId()));

        LeaveType lt = leaveTypeRepository.findByCompanyIdAndId(companyId, request.leaveTypeId())
                .orElseThrow(() -> new EntityNotFoundException("Leave type not found: " + request.leaveTypeId()));

        long days = ChronoUnit.DAYS.between(request.fromDate(), request.toDate()) + 1;
        if (days <= 0) throw new IllegalArgumentException("to_date must be >= from_date");

        int year = request.fromDate().getYear();
        LeaveEntitlement entitlement = entitlementRepository
                .findByEmployeeIdAndLeaveTypeIdAndYear(request.employeeId(), request.leaveTypeId(), year)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No leave entitlement for employee " + emp.getEmpNumber() + " leave type " + lt.getCode() + " year " + year));

        BigDecimal remaining = entitlement.getEntitledDays().subtract(entitlement.getUsedDays());
        BigDecimal daysRequested = BigDecimal.valueOf(days);
        if (daysRequested.compareTo(remaining) > 0) {
            throw new IllegalArgumentException(
                    "Insufficient leave balance. Requested: " + daysRequested + ", Remaining: " + remaining);
        }

        String requestNumber = platformApi.nextDocumentNumber("LEAVE_REQUEST");

        LeaveRequest lr = new LeaveRequest();
        lr.setCompanyId(companyId);
        lr.setRequestNumber(requestNumber);
        lr.setEmployeeId(request.employeeId());
        lr.setLeaveTypeId(request.leaveTypeId());
        lr.setFromDate(request.fromDate());
        lr.setToDate(request.toDate());
        lr.setDaysRequested(daysRequested);
        lr.setReason(request.reason());

        LeaveRequest saved = requestRepository.save(lr);

        // Initiate approval (uses platform approval engine — leave request type must be configured)
        try {
            UUID instanceId = platformApi.initiateApproval(
                    "LEAVE_REQUEST", saved.getId(), requestNumber, null);
            saved.setApprovalInstanceId(instanceId);
            saved = requestRepository.save(saved);
        } catch (Exception ex) {
            log.warn("No approval workflow for LEAVE_REQUEST — auto-approving: {}", ex.getMessage());
            saved.setStatus("approved");
            entitlement.setUsedDays(entitlement.getUsedDays().add(daysRequested));
            entitlementRepository.save(entitlement);
            saved = requestRepository.save(saved);
        }
        log.info("Leave request {} submitted for employee {}", requestNumber, emp.getEmpNumber());
        return toLeaveRequestDto(saved, emp, lt);
    }

    @HasPermission("hr:manage_leave")
    @Transactional(readOnly = true)
    public Page<LeaveRequestDto> listLeaveRequests(String status, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Page<LeaveRequest> page = status != null
                ? requestRepository.findByCompanyIdAndStatusOrderByCreatedAtDesc(companyId, status, pageable)
                : requestRepository.findByCompanyIdOrderByCreatedAtDesc(companyId, pageable);
        return page.map(lr -> {
            Employee emp = employeeRepository.findById(lr.getEmployeeId()).orElse(null);
            LeaveType lt  = leaveTypeRepository.findById(lr.getLeaveTypeId()).orElse(null);
            return toLeaveRequestDto(lr, emp, lt);
        });
    }

    @HasPermission("hr:manage_leave")
    @Transactional
    public LeaveRequestDto cancelLeaveRequest(UUID requestId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        LeaveRequest lr = requestRepository.findByCompanyIdAndId(companyId, requestId)
                .orElseThrow(() -> new EntityNotFoundException("Leave request not found: " + requestId));

        if (!"pending_approval".equals(lr.getStatus())) {
            throw new IllegalStateException("Only pending_approval leave requests can be cancelled");
        }
        lr.setStatus("cancelled");
        LeaveRequest saved = requestRepository.save(lr);

        Employee emp = employeeRepository.findById(lr.getEmployeeId()).orElse(null);
        LeaveType lt  = leaveTypeRepository.findById(lr.getLeaveTypeId()).orElse(null);
        return toLeaveRequestDto(saved, emp, lt);
    }

    // ── Approval callback ────────────────────────────────────────────────────────

    @Transactional
    public void handleApprovalResult(UUID approvalInstanceId, String decision) {
        requestRepository.findByApprovalInstanceId(approvalInstanceId).ifPresent(lr -> {
            if ("approved".equals(decision)) {
                lr.setStatus("approved");
                entitlementRepository.findByEmployeeIdAndLeaveTypeIdAndYear(
                        lr.getEmployeeId(), lr.getLeaveTypeId(), lr.getFromDate().getYear())
                        .ifPresent(ent -> {
                            ent.setUsedDays(ent.getUsedDays().add(lr.getDaysRequested()));
                            entitlementRepository.save(ent);
                        });
            } else {
                lr.setStatus("rejected");
            }
            requestRepository.save(lr);
        });
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private LeaveTypeDto toLeaveTypeDto(LeaveType lt) {
        return new LeaveTypeDto(lt.getId(), lt.getCode(), lt.getName(),
                lt.getDaysPerYear(), lt.isPaid(), lt.isCarryForward());
    }

    private LeaveRequestDto toLeaveRequestDto(LeaveRequest lr, Employee emp, LeaveType lt) {
        String empName  = emp != null  ? emp.getFirstName() + " " + emp.getLastName() : null;
        String typeName = lt  != null  ? lt.getName()  : null;
        return new LeaveRequestDto(lr.getId(), lr.getRequestNumber(), lr.getEmployeeId(),
                empName, lr.getLeaveTypeId(), typeName,
                lr.getFromDate(), lr.getToDate(), lr.getDaysRequested(),
                lr.getReason(), lr.getStatus(), lr.getCreatedAt());
    }
}
