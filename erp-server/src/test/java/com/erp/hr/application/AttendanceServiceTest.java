package com.erp.hr.application;

import com.erp.hr.domain.Attendance;
import com.erp.hr.domain.Employee;
import com.erp.hr.infrastructure.AttendanceRepository;
import com.erp.hr.infrastructure.EmployeeRepository;
import com.erp.hr.web.dto.AttendanceDto;
import com.erp.hr.web.dto.AttendanceSummaryDto;
import com.erp.hr.web.dto.RecordAttendanceRequest;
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
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AttendanceServiceTest {

    @Mock AttendanceRepository attendanceRepository;
    @Mock EmployeeRepository   employeeRepository;
    @Mock PlatformApi         platformApi;

    @InjectMocks AttendanceService service;

    private final UUID companyId  = UUID.randomUUID();
    private final UUID employeeId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(platformApi.getCurrentCompanyId()).thenReturn(companyId);
        when(platformApi.getCurrentUserId()).thenReturn(UUID.randomUUID());
    }

    @Test
    void recordAttendance_createsNewRecord() {
        Employee emp = employee();
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId))
                .thenReturn(Optional.of(emp));
        when(attendanceRepository.findByEmployeeIdAndAttendanceDate(any(), any()))
                .thenReturn(Optional.empty());

        Attendance saved = attendance(LocalDate.of(2026, 6, 1), "present");
        when(attendanceRepository.save(any())).thenReturn(saved);

        var req = new RecordAttendanceRequest(employeeId, LocalDate.of(2026, 6, 1),
                "present", LocalTime.of(8, 0), LocalTime.of(17, 0),
                BigDecimal.ZERO, null);

        AttendanceDto dto = service.recordAttendance(req);

        ArgumentCaptor<Attendance> captor = ArgumentCaptor.forClass(Attendance.class);
        verify(attendanceRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("present");
        assertThat(captor.getValue().getInTime()).isEqualTo(LocalTime.of(8, 0));
    }

    @Test
    void recordAttendance_updatesExistingRecord() {
        Employee emp = employee();
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId))
                .thenReturn(Optional.of(emp));

        Attendance existing = attendance(LocalDate.of(2026, 6, 1), "present");
        when(attendanceRepository.findByEmployeeIdAndAttendanceDate(any(), any()))
                .thenReturn(Optional.of(existing));
        when(attendanceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var req = new RecordAttendanceRequest(employeeId, LocalDate.of(2026, 6, 1),
                "half_day", null, null, BigDecimal.ZERO, "Left early");

        AttendanceDto dto = service.recordAttendance(req);

        assertThat(dto.status()).isEqualTo("half_day");
        assertThat(dto.notes()).isEqualTo("Left early");
    }

    @Test
    void getSummary_countsStatusesCorrectly() {
        Employee emp = employee();
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId))
                .thenReturn(Optional.of(emp));

        LocalDate from = LocalDate.of(2026, 6, 1);
        LocalDate to   = LocalDate.of(2026, 6, 30);

        List<Attendance> records = List.of(
                attendance(LocalDate.of(2026, 6, 1), "present"),
                attendance(LocalDate.of(2026, 6, 2), "present"),
                attendance(LocalDate.of(2026, 6, 3), "absent"),
                attendance(LocalDate.of(2026, 6, 4), "half_day"),
                attendance(LocalDate.of(2026, 6, 5), "on_leave")
        );
        when(attendanceRepository.findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                companyId, employeeId, from, to)).thenReturn(records);

        AttendanceSummaryDto summary = service.getSummary(employeeId, 2026, 6);

        assertThat(summary.presentDays()).isEqualTo(2);
        assertThat(summary.absentDays()).isEqualTo(1);
        assertThat(summary.halfDays()).isEqualTo(1);
        assertThat(summary.onLeaveDays()).isEqualTo(1);
        assertThat(summary.totalOvertimeHours()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void getSummary_sumsOvertimeHours() {
        Employee emp = employee();
        when(employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId))
                .thenReturn(Optional.of(emp));

        Attendance a1 = attendance(LocalDate.of(2026, 6, 1), "present");
        a1.setOvertimeHours(new BigDecimal("2.5"));
        Attendance a2 = attendance(LocalDate.of(2026, 6, 2), "present");
        a2.setOvertimeHours(new BigDecimal("1.5"));

        when(attendanceRepository.findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                eq(companyId), eq(employeeId), any(), any())).thenReturn(List.of(a1, a2));

        AttendanceSummaryDto summary = service.getSummary(employeeId, 2026, 6);

        assertThat(summary.totalOvertimeHours()).isEqualByComparingTo("4.0");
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

    private Attendance attendance(LocalDate date, String status) {
        Attendance a = new Attendance();
        a.setId(UUID.randomUUID());
        a.setCompanyId(companyId);
        a.setEmployeeId(employeeId);
        a.setAttendanceDate(date);
        a.setStatus(status);
        a.setOvertimeHours(BigDecimal.ZERO);
        a.setSource("manual");
        return a;
    }
}
