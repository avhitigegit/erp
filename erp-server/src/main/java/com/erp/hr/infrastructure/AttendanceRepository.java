package com.erp.hr.infrastructure;

import com.erp.hr.domain.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {

    Optional<Attendance> findByEmployeeIdAndAttendanceDate(UUID employeeId, LocalDate date);

    List<Attendance> findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
            UUID companyId, UUID employeeId, LocalDate from, LocalDate to);

    List<Attendance> findByCompanyIdAndAttendanceDateBetweenOrderByEmployeeIdAscAttendanceDateAsc(
            UUID companyId, LocalDate from, LocalDate to);

    @Query("""
            SELECT COUNT(a) FROM Attendance a
            WHERE a.employeeId = :employeeId
              AND a.attendanceDate >= :from
              AND a.attendanceDate <= :to
              AND a.status = 'present'
            """)
    long countPresentDays(@Param("employeeId") UUID employeeId,
                          @Param("from") LocalDate from,
                          @Param("to") LocalDate to);

    @Query("""
            SELECT COALESCE(SUM(a.overtimeHours), 0) FROM Attendance a
            WHERE a.employeeId = :employeeId
              AND a.attendanceDate >= :from
              AND a.attendanceDate <= :to
            """)
    java.math.BigDecimal sumOvertimeHours(@Param("employeeId") UUID employeeId,
                                           @Param("from") LocalDate from,
                                           @Param("to") LocalDate to);
}
