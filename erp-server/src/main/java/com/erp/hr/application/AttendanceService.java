package com.erp.hr.application;

import com.erp.hr.domain.Attendance;
import com.erp.hr.domain.Employee;
import com.erp.hr.infrastructure.AttendanceRepository;
import com.erp.hr.infrastructure.EmployeeRepository;
import com.erp.hr.web.dto.*;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository   employeeRepository;
    private final PlatformApi         platformApi;

    @HasPermission("hr:manage_attendance")
    @Transactional
    public AttendanceDto recordAttendance(RecordAttendanceRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        Employee emp = employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, request.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + request.employeeId()));

        Attendance existing = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(request.employeeId(), request.attendanceDate())
                .orElse(new Attendance());

        existing.setCompanyId(companyId);
        existing.setEmployeeId(request.employeeId());
        existing.setAttendanceDate(request.attendanceDate());
        existing.setStatus(request.status());
        existing.setInTime(request.inTime());
        existing.setOutTime(request.outTime());
        existing.setOvertimeHours(request.overtimeHours() != null ? request.overtimeHours() : BigDecimal.ZERO);
        existing.setNotes(request.notes());
        existing.setEnteredBy(userId);

        Attendance saved = attendanceRepository.save(existing);
        log.info("Attendance recorded for employee {} on {}: {}",
                emp.getEmpNumber(), request.attendanceDate(), request.status());
        return toDto(saved, emp);
    }

    @HasPermission("hr:manage_attendance")
    @Transactional
    public List<AttendanceDto> bulkRecord(List<RecordAttendanceRequest> requests) {
        return requests.stream().map(this::recordAttendance).toList();
    }

    @HasPermission("hr:manage_attendance")
    @Transactional(readOnly = true)
    public List<AttendanceDto> getAttendance(UUID employeeId, LocalDate from, LocalDate to) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Employee emp = employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeId));

        return attendanceRepository
                .findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                        companyId, employeeId, from, to)
                .stream().map(a -> toDto(a, emp)).toList();
    }

    @HasPermission("hr:manage_attendance")
    @Transactional(readOnly = true)
    public AttendanceSummaryDto getSummary(UUID employeeId, int year, int month) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Employee emp = employeeRepository.findByCompanyIdAndIdAndDeletedFalse(companyId, employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeId));

        LocalDate from = LocalDate.of(year, month, 1);
        LocalDate to   = from.withDayOfMonth(from.lengthOfMonth());

        List<Attendance> records = attendanceRepository
                .findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                        companyId, employeeId, from, to);

        long present  = records.stream().filter(a -> "present".equals(a.getStatus())).count();
        long absent   = records.stream().filter(a -> "absent".equals(a.getStatus())).count();
        long halfDay  = records.stream().filter(a -> "half_day".equals(a.getStatus())).count();
        long onLeave  = records.stream().filter(a -> "on_leave".equals(a.getStatus())).count();
        BigDecimal ot = records.stream()
                .map(Attendance::getOvertimeHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new AttendanceSummaryDto(employeeId,
                emp.getFirstName() + " " + emp.getLastName(),
                year, month, present, absent, halfDay, onLeave, ot);
    }

    private AttendanceDto toDto(Attendance a, Employee emp) {
        return new AttendanceDto(
                a.getId(), a.getEmployeeId(),
                emp.getFirstName() + " " + emp.getLastName(),
                a.getAttendanceDate(), a.getStatus(),
                a.getInTime(), a.getOutTime(),
                a.getOvertimeHours(), a.getSource(), a.getNotes());
    }
}
