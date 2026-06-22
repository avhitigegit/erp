package com.erp.hr.application;

import com.erp.hr.domain.*;
import com.erp.hr.infrastructure.*;
import com.erp.hr.web.dto.CreatePayrollRunRequest;
import com.erp.hr.web.dto.PayrollRunDto;
import com.erp.hr.web.dto.PayslipDto;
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
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PayrollServiceTest {

    @Mock PayrollRunRepository    runRepository;
    @Mock PayslipRepository       payslipRepository;
    @Mock EmployeeRepository      employeeRepository;
    @Mock AttendanceRepository    attendanceRepository;
    @Mock SalaryAdvanceRepository advanceRepository;
    @Mock SalaryAdvanceService    salaryAdvanceService;
    @Mock PlatformApi            platformApi;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks PayrollService service;

    private final UUID companyId = UUID.randomUUID();
    private final UUID userId    = UUID.randomUUID();
    private final UUID runId     = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(platformApi.getCurrentCompanyId()).thenReturn(companyId);
        when(platformApi.getCurrentUserId()).thenReturn(userId);
        when(platformApi.getEpfEmployeeRate()).thenReturn(8.0);
        when(platformApi.getEpfEmployerRate()).thenReturn(12.0);
        when(platformApi.getEtfRate()).thenReturn(3.0);
    }

    // ── createRun ────────────────────────────────────────────────────────────────

    @Test
    void createRun_returnsDraftRunWithNumber() {
        when(runRepository.existsByCompanyIdAndPeriodYearAndPeriodMonthAndRunType(
                companyId, 2026, 6, "monthly")).thenReturn(false);
        when(platformApi.nextDocumentNumber("PAYROLL_RUN")).thenReturn("PAY-RUN-2026-0001");
        when(runRepository.save(any())).thenAnswer(inv -> {
            PayrollRun r = inv.getArgument(0);
            r.setId(runId);
            return r;
        });

        PayrollRunDto dto = service.createRun(new CreatePayrollRunRequest(2026, 6, "monthly"));

        assertThat(dto.runNumber()).isEqualTo("PAY-RUN-2026-0001");
        assertThat(dto.status()).isEqualTo("draft");
        assertThat(dto.periodYear()).isEqualTo(2026);
        assertThat(dto.periodMonth()).isEqualTo(6);
    }

    @Test
    void createRun_throwsWhenDuplicatePeriod() {
        when(runRepository.existsByCompanyIdAndPeriodYearAndPeriodMonthAndRunType(
                companyId, 2026, 6, "monthly")).thenReturn(true);

        assertThatThrownBy(() -> service.createRun(new CreatePayrollRunRequest(2026, 6, "monthly")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already exists");
    }

    // ── calculateRun — monthly salaried ─────────────────────────────────────────

    @Test
    void calculateRun_monthly_computesGrossAndEpfCorrectly() {
        PayrollRun run = draftRun("monthly");
        when(runRepository.findByCompanyIdAndId(companyId, runId)).thenReturn(Optional.of(run));
        when(runRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Employee emp = employee("permanent", new BigDecimal("50000"), null);
        when(employeeRepository.findByCompanyIdAndTypeAndStatusAndDeletedFalse(companyId, "permanent", "active"))
                .thenReturn(List.of(emp));
        when(employeeRepository.findByCompanyIdAndTypeAndStatusAndDeletedFalse(companyId, "contract", "active"))
                .thenReturn(List.of());

        // Full month attendance — all present
        when(attendanceRepository.findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                eq(companyId), eq(emp.getId()), any(), any()))
                .thenReturn(fullMonthAttendance(emp.getId(), 2026, 6));

        when(advanceRepository.totalMonthlyDeductionByEmployee(emp.getId())).thenReturn(BigDecimal.ZERO);
        when(payslipRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PayrollRunDto dto = service.calculateRun(runId);

        // basicSalary=50000, no absent, no OT → gross=50000
        assertThat(dto.totalGross()).isEqualByComparingTo("50000.00");
        // EPF employee = 50000 * 8% = 4000
        assertThat(dto.totalEpfEmployee()).isEqualByComparingTo("4000.00");
        // EPF employer = 50000 * 12% = 6000
        assertThat(dto.totalEpfEmployer()).isEqualByComparingTo("6000.00");
        // ETF = 50000 * 3% = 1500
        assertThat(dto.totalEtf()).isEqualByComparingTo("1500.00");
        // Net = 50000 - 4000 = 46000
        assertThat(dto.totalNet()).isEqualByComparingTo("46000.00");
    }

    @Test
    void calculateRun_monthly_deductsNoPayForAbsences() {
        PayrollRun run = draftRun("monthly");
        when(runRepository.findByCompanyIdAndId(companyId, runId)).thenReturn(Optional.of(run));
        when(runRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Employee emp = employee("permanent", new BigDecimal("60000"), null);
        when(employeeRepository.findByCompanyIdAndTypeAndStatusAndDeletedFalse(companyId, "permanent", "active"))
                .thenReturn(List.of(emp));
        when(employeeRepository.findByCompanyIdAndTypeAndStatusAndDeletedFalse(companyId, "contract", "active"))
                .thenReturn(List.of());

        // June 2026: 30 days, 4 Sundays → 26 working days
        // Simulate 2 absent days
        List<Attendance> recs = fullMonthAttendance(emp.getId(), 2026, 6);
        recs.get(0).setStatus("absent");
        recs.get(1).setStatus("absent");
        when(attendanceRepository.findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                eq(companyId), eq(emp.getId()), any(), any())).thenReturn(recs);

        when(advanceRepository.totalMonthlyDeductionByEmployee(emp.getId())).thenReturn(BigDecimal.ZERO);
        when(payslipRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PayrollRunDto dto = service.calculateRun(runId);

        // Daily rate = 60000 / 26 = ~2307.69, NoPay = 2 * 2307.69 = ~4615.38
        // Gross = 60000 - 4615.38 ≈ 55384.62
        assertThat(dto.totalGross()).isGreaterThan(new BigDecimal("55000"))
                                    .isLessThan(new BigDecimal("56000"));
    }

    // ── calculateRun — daily wage ────────────────────────────────────────────────

    @Test
    void calculateRun_dailyWage_computesGrossFromDaysWorked() {
        PayrollRun run = draftRun("daily_wage");
        when(runRepository.findByCompanyIdAndId(companyId, runId)).thenReturn(Optional.of(run));
        when(runRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Employee emp = employee("casual_daily", null, new BigDecimal("2500"));
        when(employeeRepository.findByCompanyIdAndTypeAndStatusAndDeletedFalse(companyId, "casual_daily", "active"))
                .thenReturn(List.of(emp));

        // 10 present days
        List<Attendance> recs = presentDays(emp.getId(), companyId, 2026, 6, 10);
        when(attendanceRepository.findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                eq(companyId), eq(emp.getId()), any(), any())).thenReturn(recs);

        when(advanceRepository.totalMonthlyDeductionByEmployee(emp.getId())).thenReturn(BigDecimal.ZERO);
        when(payslipRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PayrollRunDto dto = service.calculateRun(runId);

        // Gross = 2500 * 10 = 25000, no EPF (no epfNumber), net = 25000
        assertThat(dto.totalGross()).isEqualByComparingTo("25000.00");
        assertThat(dto.totalEpfEmployee()).isEqualByComparingTo("0.00");
        assertThat(dto.totalNet()).isEqualByComparingTo("25000.00");
    }

    // ── approveRun ───────────────────────────────────────────────────────────────

    @Test
    void approveRun_transitionsDraftToApproved() {
        PayrollRun run = draftRun("monthly");
        run.setTotalGross(new BigDecimal("100000"));
        when(runRepository.findByCompanyIdAndId(companyId, runId)).thenReturn(Optional.of(run));
        when(runRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PayrollRunDto dto = service.approveRun(runId);

        assertThat(dto.status()).isEqualTo("approved");
        assertThat(dto.approvedAt()).isNotNull();
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private PayrollRun draftRun(String type) {
        PayrollRun r = new PayrollRun();
        r.setId(runId);
        r.setCompanyId(companyId);
        r.setRunNumber("PAY-RUN-2026-0001");
        r.setPeriodYear(2026);
        r.setPeriodMonth(6);
        r.setRunType(type);
        r.setStatus("draft");
        return r;
    }

    private Employee employee(String type, BigDecimal basicSalary, BigDecimal dailyRate) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setCompanyId(companyId);
        e.setEmpNumber("EMP-001");
        e.setFirstName("Kamal");
        e.setLastName("Perera");
        e.setType(type);
        e.setBasicSalary(basicSalary);
        e.setDailyRate(dailyRate);
        e.setStatus("active");
        e.setJoinDate(LocalDate.of(2024, 1, 1));
        return e;
    }

    private List<Attendance> fullMonthAttendance(UUID employeeId, int year, int month) {
        java.time.YearMonth ym = java.time.YearMonth.of(year, month);
        List<Attendance> recs = new java.util.ArrayList<>();
        for (int day = 1; day <= ym.lengthOfMonth(); day++) {
            LocalDate date = LocalDate.of(year, month, day);
            if (date.getDayOfWeek() != java.time.DayOfWeek.SUNDAY) {
                Attendance a = new Attendance();
                a.setId(UUID.randomUUID());
                a.setCompanyId(companyId);
                a.setEmployeeId(employeeId);
                a.setAttendanceDate(date);
                a.setStatus("present");
                a.setOvertimeHours(BigDecimal.ZERO);
                a.setSource("manual");
                recs.add(a);
            }
        }
        return recs;
    }

    private List<Attendance> presentDays(UUID employeeId, UUID cId, int year, int month, int count) {
        List<Attendance> recs = new java.util.ArrayList<>();
        LocalDate start = LocalDate.of(year, month, 1);
        for (int i = 0; i < count; i++) {
            Attendance a = new Attendance();
            a.setId(UUID.randomUUID());
            a.setCompanyId(cId);
            a.setEmployeeId(employeeId);
            a.setAttendanceDate(start.plusDays(i));
            a.setStatus("present");
            a.setOvertimeHours(BigDecimal.ZERO);
            a.setSource("manual");
            recs.add(a);
        }
        return recs;
    }
}
