package com.erp.hr.application;

import com.erp.hr.domain.Employee;
import com.erp.hr.domain.LeaveEntitlement;
import com.erp.hr.domain.LeaveRequest;
import com.erp.hr.domain.LeaveType;
import com.erp.hr.infrastructure.*;
import com.erp.hr.web.dto.*;
import com.erp.platform.api.PlatformApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LeaveServiceTest {

    @Mock LeaveTypeRepository        leaveTypeRepository;
    @Mock LeaveEntitlementRepository entitlementRepository;
    @Mock LeaveRequestRepository     requestRepository;
    @Mock EmployeeRepository         employeeRepository;
    @Mock PlatformApi               platformApi;

    @InjectMocks LeaveService service;

    private final UUID companyId  = UUID.randomUUID();
    private final UUID employeeId = UUID.randomUUID();
    private final UUID leaveTypeId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(platformApi.getCurrentCompanyId()).thenReturn(companyId);
        when(platformApi.getCurrentUserId()).thenReturn(UUID.randomUUID());
    }

    @Test
    void submitLeaveRequest_calculatesCorrectDays() {
        when(platformApi.nextDocumentNumber("LEAVE_REQUEST")).thenReturn("LEAVE-2026-0001");

        Employee emp = employee();
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId)).thenReturn(Optional.of(emp));

        LeaveType lt = leaveType("AL", 14);
        when(leaveTypeRepository.findByCompanyIdAndId(companyId, leaveTypeId)).thenReturn(Optional.of(lt));

        LeaveEntitlement ent = entitlement(new BigDecimal("14"), new BigDecimal("2"));
        when(entitlementRepository.findByEmployeeIdAndLeaveTypeIdAndYear(employeeId, leaveTypeId, 2026))
                .thenReturn(Optional.of(ent));

        LeaveRequest saved = leaveRequest(3);
        when(requestRepository.save(any())).thenReturn(saved);

        // initiateApproval throws to simulate "no workflow" — auto-approve path
        when(platformApi.initiateApproval(any(), any(), any(), any()))
                .thenThrow(new IllegalStateException("No workflow for LEAVE_REQUEST"));

        SubmitLeaveRequest req = new SubmitLeaveRequest(
                employeeId, leaveTypeId,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12), "Annual holiday");

        LeaveRequestDto dto = service.submitLeaveRequest(req);

        // 3 days: 10, 11, 12
        assertThat(dto.daysRequested()).isEqualByComparingTo("3");
        assertThat(dto.requestNumber()).isEqualTo("LEAVE-2026-0001");
    }

    @Test
    void submitLeaveRequest_insufficientBalance_throws() {
        Employee emp = employee();
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId)).thenReturn(Optional.of(emp));

        LeaveType lt = leaveType("AL", 14);
        when(leaveTypeRepository.findByCompanyIdAndId(companyId, leaveTypeId)).thenReturn(Optional.of(lt));

        // Only 1 day remaining
        LeaveEntitlement ent = entitlement(new BigDecimal("14"), new BigDecimal("13"));
        when(entitlementRepository.findByEmployeeIdAndLeaveTypeIdAndYear(employeeId, leaveTypeId, 2026))
                .thenReturn(Optional.of(ent));

        SubmitLeaveRequest req = new SubmitLeaveRequest(
                employeeId, leaveTypeId,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12), "Need more days");

        assertThatThrownBy(() -> service.submitLeaveRequest(req))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Insufficient");
    }

    @Test
    void handleApprovalResult_approved_updatesEntitlement() {
        UUID instanceId = UUID.randomUUID();
        LeaveRequest lr = leaveRequest(3);
        lr.setApprovalInstanceId(instanceId);
        lr.setFromDate(LocalDate.of(2026, 3, 10));
        lr.setToDate(LocalDate.of(2026, 3, 12));

        when(requestRepository.findByApprovalInstanceId(instanceId)).thenReturn(Optional.of(lr));
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LeaveEntitlement ent = entitlement(new BigDecimal("14"), new BigDecimal("2"));
        when(entitlementRepository.findByEmployeeIdAndLeaveTypeIdAndYear(any(), any(), anyInt()))
                .thenReturn(Optional.of(ent));
        when(entitlementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.handleApprovalResult(instanceId, "approved");

        ArgumentCaptor<LeaveRequest> lrCaptor = ArgumentCaptor.forClass(LeaveRequest.class);
        verify(requestRepository).save(lrCaptor.capture());
        assertThat(lrCaptor.getValue().getStatus()).isEqualTo("approved");

        ArgumentCaptor<LeaveEntitlement> entCaptor = ArgumentCaptor.forClass(LeaveEntitlement.class);
        verify(entitlementRepository).save(entCaptor.capture());
        assertThat(entCaptor.getValue().getUsedDays()).isEqualByComparingTo("5"); // 2 + 3
    }

    @Test
    void handleApprovalResult_rejected_doesNotUpdateEntitlement() {
        UUID instanceId = UUID.randomUUID();
        LeaveRequest lr = leaveRequest(3);
        lr.setApprovalInstanceId(instanceId);
        when(requestRepository.findByApprovalInstanceId(instanceId)).thenReturn(Optional.of(lr));
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.handleApprovalResult(instanceId, "rejected");

        verify(entitlementRepository, never()).save(any());
        ArgumentCaptor<LeaveRequest> cap = ArgumentCaptor.forClass(LeaveRequest.class);
        verify(requestRepository).save(cap.capture());
        assertThat(cap.getValue().getStatus()).isEqualTo("rejected");
    }

    @Test
    void grantYearlyEntitlements_skipsExisting() {
        Employee emp = employee();
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId))
                .thenReturn(Optional.of(emp));

        LeaveType lt = leaveType("AL", 14);
        when(leaveTypeRepository.findByCompanyId(companyId)).thenReturn(java.util.List.of(lt));

        // already has entitlement
        when(entitlementRepository.findByEmployeeIdAndLeaveTypeIdAndYear(employeeId, lt.getId(), 2026))
                .thenReturn(Optional.of(entitlement(BigDecimal.valueOf(14), BigDecimal.ZERO)));

        service.grantYearlyEntitlements(employeeId, 2026);

        verify(entitlementRepository, never()).save(any());
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private Employee employee() {
        Employee e = new Employee();
        e.setId(employeeId);
        e.setCompanyId(companyId);
        e.setEmpNumber("EMP-2026-0001");
        e.setFirstName("Kamal");
        e.setLastName("Perera");
        e.setType("permanent");
        e.setJoinDate(LocalDate.now());
        e.setStatus("active");
        return e;
    }

    private LeaveType leaveType(String code, int days) {
        LeaveType lt = new LeaveType();
        lt.setId(leaveTypeId);
        lt.setCompanyId(companyId);
        lt.setCode(code);
        lt.setName("Annual Leave");
        lt.setDaysPerYear(days);
        lt.setPaid(true);
        return lt;
    }

    private LeaveEntitlement entitlement(BigDecimal entitled, BigDecimal used) {
        LeaveEntitlement ent = new LeaveEntitlement();
        ent.setId(UUID.randomUUID());
        ent.setEmployeeId(employeeId);
        ent.setLeaveTypeId(leaveTypeId);
        ent.setYear(2026);
        ent.setEntitledDays(entitled);
        ent.setUsedDays(used);
        return ent;
    }

    private LeaveRequest leaveRequest(int days) {
        LeaveRequest lr = new LeaveRequest();
        lr.setId(UUID.randomUUID());
        lr.setCompanyId(companyId);
        lr.setRequestNumber("LEAVE-2026-0001");
        lr.setEmployeeId(employeeId);
        lr.setLeaveTypeId(leaveTypeId);
        lr.setFromDate(LocalDate.of(2026, 3, 10));
        lr.setToDate(LocalDate.of(2026, 3, 10).plusDays(days - 1));
        lr.setDaysRequested(BigDecimal.valueOf(days));
        lr.setStatus("pending_approval");
        return lr;
    }
}
