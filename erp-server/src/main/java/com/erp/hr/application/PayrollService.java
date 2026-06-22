package com.erp.hr.application;

import com.erp.hr.api.PayrollRunPostedEvent;
import com.erp.hr.domain.*;
import com.erp.hr.infrastructure.*;
import com.erp.hr.web.dto.*;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayrollService {

    private final PayrollRunRepository    runRepository;
    private final PayslipRepository       payslipRepository;
    private final EmployeeRepository      employeeRepository;
    private final AttendanceRepository    attendanceRepository;
    private final SalaryAdvanceRepository advanceRepository;
    private final SalaryAdvanceService    salaryAdvanceService;
    private final PlatformApi            platformApi;
    private final ApplicationEventPublisher eventPublisher;

    @HasPermission("hr:run_payroll")
    @Transactional
    public PayrollRunDto createRun(CreatePayrollRunRequest req) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        if (runRepository.existsByCompanyIdAndPeriodYearAndPeriodMonthAndRunType(
                companyId, req.periodYear(), req.periodMonth(), req.runType())) {
            throw new IllegalStateException(
                    "Payroll run already exists for " + req.periodYear() + "/" + req.periodMonth()
                    + " type=" + req.runType());
        }

        String runNumber = platformApi.nextDocumentNumber("PAYROLL_RUN");

        PayrollRun run = new PayrollRun();
        run.setCompanyId(companyId);
        run.setRunNumber(runNumber);
        run.setPeriodYear(req.periodYear());
        run.setPeriodMonth(req.periodMonth());
        run.setRunType(req.runType());
        run.setStatus("draft");
        run.setCreatedBy(userId);

        PayrollRun saved = runRepository.save(run);
        log.info("Payroll run {} created for {}/{}", saved.getRunNumber(), req.periodYear(), req.periodMonth());
        return toDto(saved);
    }

    @HasPermission("hr:run_payroll")
    @Transactional
    public PayrollRunDto calculateRun(UUID runId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PayrollRun run = runRepository.findByCompanyIdAndId(companyId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Payroll run not found: " + runId));

        if (!"draft".equals(run.getStatus())) {
            throw new IllegalStateException("Only draft runs can be calculated");
        }

        payslipRepository.deleteByPayrollRunId(runId);

        LocalDate from = LocalDate.of(run.getPeriodYear(), run.getPeriodMonth(), 1);
        LocalDate to   = from.with(TemporalAdjusters.lastDayOfMonth());
        BigDecimal workingDays = workingDaysInMonth(run.getPeriodYear(), run.getPeriodMonth());

        List<String> types = "monthly".equals(run.getRunType())
                ? List.of("permanent", "contract")
                : List.of("casual_daily");

        List<Employee> employees = types.stream()
                .flatMap(t -> employeeRepository
                        .findByCompanyIdAndTypeAndStatusAndDeletedFalse(companyId, t, "active").stream())
                .toList();

        double epfEmpRate = platformApi.getEpfEmployeeRate();
        double epfErRate  = platformApi.getEpfEmployerRate();
        double etfRate    = platformApi.getEtfRate();

        BigDecimal totalGross  = BigDecimal.ZERO;
        BigDecimal totalNet    = BigDecimal.ZERO;
        BigDecimal totalEpfEmp = BigDecimal.ZERO;
        BigDecimal totalEpfEr  = BigDecimal.ZERO;
        BigDecimal totalEtf    = BigDecimal.ZERO;
        BigDecimal totalAdvDed = BigDecimal.ZERO;

        for (Employee emp : employees) {
            Payslip ps = "monthly".equals(run.getRunType())
                    ? calcMonthly(run, emp, from, to, workingDays, epfEmpRate, epfErRate, etfRate)
                    : calcDailyWage(run, emp, from, to, epfEmpRate, epfErRate, etfRate);

            payslipRepository.save(ps);

            totalGross  = totalGross.add(ps.getGrossSalary());
            totalNet    = totalNet.add(ps.getNetSalary());
            totalEpfEmp = totalEpfEmp.add(ps.getEpfEmployee());
            totalEpfEr  = totalEpfEr.add(ps.getEpfEmployer());
            totalEtf    = totalEtf.add(ps.getEtf());
            totalAdvDed = totalAdvDed.add(ps.getAdvanceDeduction());
        }

        run.setTotalGross(totalGross);
        run.setTotalNet(totalNet);
        run.setTotalEpfEmployee(totalEpfEmp);
        run.setTotalEpfEmployer(totalEpfEr);
        run.setTotalEtf(totalEtf);
        run.setTotalAdvanceDeduction(totalAdvDed);

        PayrollRun saved = runRepository.save(run);
        log.info("Payroll run {} calculated: {} employees, gross={}", saved.getRunNumber(), employees.size(), totalGross);
        return toDto(saved);
    }

    @HasPermission("hr:run_payroll")
    @Transactional
    public PayrollRunDto approveRun(UUID runId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        PayrollRun run = runRepository.findByCompanyIdAndId(companyId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Payroll run not found: " + runId));

        if (!"draft".equals(run.getStatus())) {
            throw new IllegalStateException("Only draft runs can be approved");
        }
        if (run.getTotalGross() == null) {
            throw new IllegalStateException("Run must be calculated before approval");
        }

        run.setStatus("approved");
        run.setApprovedBy(userId);
        run.setApprovedAt(Instant.now());
        return toDto(runRepository.save(run));
    }

    @HasPermission("hr:run_payroll")
    @Transactional
    public PayrollRunDto postRun(UUID runId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        PayrollRun run = runRepository.findByCompanyIdAndId(companyId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Payroll run not found: " + runId));

        if (!"approved".equals(run.getStatus())) {
            throw new IllegalStateException("Only approved runs can be posted");
        }

        run.setStatus("posted");
        run.setPostedAt(Instant.now());
        PayrollRun saved = runRepository.save(run);

        // Reduce outstanding advance balances
        payslipRepository.findByPayrollRunId(runId).stream()
                .filter(ps -> ps.getAdvanceDeduction().compareTo(BigDecimal.ZERO) > 0)
                .forEach(ps -> salaryAdvanceService.reduceOutstandingBalance(
                        ps.getEmployeeId(), ps.getAdvanceDeduction()));

        // Net for journal = gross - epfEmployee (advances only reduce bank payment, not journal)
        BigDecimal netForJournal = saved.getTotalGross()
                .subtract(saved.getTotalEpfEmployee() != null ? saved.getTotalEpfEmployee() : BigDecimal.ZERO);

        eventPublisher.publishEvent(new PayrollRunPostedEvent(
                saved.getId(), companyId, userId,
                saved.getPeriodYear(), saved.getPeriodMonth(),
                saved.getTotalGross(), netForJournal,
                saved.getTotalEpfEmployee() != null ? saved.getTotalEpfEmployee() : BigDecimal.ZERO,
                saved.getTotalEpfEmployer() != null ? saved.getTotalEpfEmployer() : BigDecimal.ZERO,
                saved.getTotalEtf() != null ? saved.getTotalEtf() : BigDecimal.ZERO));

        log.info("Payroll run {} posted, journal event fired", saved.getRunNumber());
        return toDto(saved);
    }

    @HasPermission("hr:run_payroll")
    @Transactional
    public PayrollRunDto markPaid(UUID runId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PayrollRun run = runRepository.findByCompanyIdAndId(companyId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Payroll run not found: " + runId));

        if (!"posted".equals(run.getStatus())) {
            throw new IllegalStateException("Only posted runs can be marked as paid");
        }

        run.setStatus("paid");
        return toDto(runRepository.save(run));
    }

    @HasPermission("hr:run_payroll")
    @Transactional(readOnly = true)
    public PayrollRunDto getPayrollRun(UUID runId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return toDto(runRepository.findByCompanyIdAndId(companyId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Payroll run not found: " + runId)));
    }

    @HasPermission("hr:run_payroll")
    @Transactional(readOnly = true)
    public List<PayrollRunDto> listPayrollRuns() {
        UUID companyId = platformApi.getCurrentCompanyId();
        return runRepository.findByCompanyIdOrderByPeriodYearDescPeriodMonthDesc(companyId)
                .stream().map(this::toDto).toList();
    }

    @HasPermission("hr:run_payroll")
    @Transactional(readOnly = true)
    public List<PayslipDto> getPayslips(UUID runId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        runRepository.findByCompanyIdAndId(companyId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Payroll run not found: " + runId));
        return payslipRepository.findByRunIdOrderByName(runId).stream().map(this::toPayslipDto).toList();
    }

    @HasPermission("hr:run_payroll")
    @Transactional(readOnly = true)
    public List<BankTransferLineDto> getBankTransferLines(UUID runId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        runRepository.findByCompanyIdAndId(companyId, runId)
                .orElseThrow(() -> new EntityNotFoundException("Payroll run not found: " + runId));
        return payslipRepository.findByRunIdOrderByName(runId).stream()
                .filter(ps -> ps.getAccountNumber() != null)
                .map(ps -> new BankTransferLineDto(
                        ps.getEmployeeId(), ps.getEmpNumber(), ps.getEmpName(),
                        ps.getBankName(), ps.getBranch(), ps.getAccountNumber(),
                        ps.getNetSalary().subtract(ps.getAdvanceDeduction()).max(BigDecimal.ZERO)))
                .toList();
    }

    @HasPermission("hr:run_payroll")
    @Transactional(readOnly = true)
    public byte[] generateBankFile(UUID runId) {
        List<BankTransferLineDto> lines = getBankTransferLines(runId);
        StringBuilder csv = new StringBuilder("emp_number,emp_name,bank,branch,account,net_amount\n");
        for (BankTransferLineDto line : lines) {
            csv.append(line.empNumber()).append(",")
               .append(escape(line.empName())).append(",")
               .append(escape(line.bankName())).append(",")
               .append(escape(line.branch())).append(",")
               .append(escape(line.accountNumber())).append(",")
               .append(line.netAmount()).append("\n");
        }
        return csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    // ── Calculation helpers ──────────────────────────────────────────────────────

    private Payslip calcMonthly(PayrollRun run, Employee emp,
                                LocalDate from, LocalDate to, BigDecimal workingDays,
                                double epfEmpRate, double epfErRate, double etfRate) {
        List<Attendance> recs = attendanceRepository
                .findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                        emp.getCompanyId(), emp.getId(), from, to);

        BigDecimal basic = emp.getBasicSalary() != null ? emp.getBasicSalary() : BigDecimal.ZERO;
        BigDecimal dailyWage = workingDays.compareTo(BigDecimal.ZERO) > 0
                ? basic.divide(workingDays, 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal hourlyRate = dailyWage.divide(BigDecimal.valueOf(8), 4, RoundingMode.HALF_UP);

        long absentCount  = recs.stream().filter(a -> "absent".equals(a.getStatus())).count();
        long halfDayCount = recs.stream().filter(a -> "half_day".equals(a.getStatus())).count();
        BigDecimal noPayDays = BigDecimal.valueOf(absentCount)
                .add(BigDecimal.valueOf(halfDayCount).multiply(new BigDecimal("0.5")));
        BigDecimal noPayAmt  = dailyWage.multiply(noPayDays).setScale(2, RoundingMode.HALF_UP);

        BigDecimal otHours = recs.stream()
                .map(a -> a.getOvertimeHours() != null ? a.getOvertimeHours() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal otPay = hourlyRate.multiply(new BigDecimal("1.5")).multiply(otHours)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal gross = basic.subtract(noPayAmt).add(otPay).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal epfEmployee = gross.multiply(BigDecimal.valueOf(epfEmpRate / 100)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal epfEmployer = gross.multiply(BigDecimal.valueOf(epfErRate  / 100)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal etf         = gross.multiply(BigDecimal.valueOf(etfRate    / 100)).setScale(2, RoundingMode.HALF_UP);

        BigDecimal advDed = advanceRepository.totalMonthlyDeductionByEmployee(emp.getId());
        advDed = advDed != null ? advDed.min(gross.subtract(epfEmployee).max(BigDecimal.ZERO)) : BigDecimal.ZERO;

        BigDecimal net = gross.subtract(epfEmployee).subtract(advDed).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDeductions = epfEmployee.add(advDed).add(noPayAmt);

        BigDecimal daysWorked = BigDecimal.valueOf(recs.stream()
                .filter(a -> "present".equals(a.getStatus())).count())
                .add(BigDecimal.valueOf(halfDayCount).multiply(new BigDecimal("0.5")));

        return buildPayslip(run, emp, daysWorked, otHours, gross, totalDeductions, net,
                epfEmployee, epfEmployer, etf, advDed, basic, otPay, noPayAmt);
    }

    private Payslip calcDailyWage(PayrollRun run, Employee emp,
                                  LocalDate from, LocalDate to,
                                  double epfEmpRate, double epfErRate, double etfRate) {
        List<Attendance> recs = attendanceRepository
                .findByCompanyIdAndEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(
                        emp.getCompanyId(), emp.getId(), from, to);

        BigDecimal rate = emp.getDailyRate() != null ? emp.getDailyRate() : BigDecimal.ZERO;
        BigDecimal hourlyRate = rate.divide(BigDecimal.valueOf(8), 4, RoundingMode.HALF_UP);

        long presentCount  = recs.stream().filter(a -> "present".equals(a.getStatus())).count();
        long halfDayCount  = recs.stream().filter(a -> "half_day".equals(a.getStatus())).count();
        BigDecimal daysWorked = BigDecimal.valueOf(presentCount)
                .add(BigDecimal.valueOf(halfDayCount).multiply(new BigDecimal("0.5")));

        BigDecimal otHours = recs.stream()
                .map(a -> a.getOvertimeHours() != null ? a.getOvertimeHours() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal otPay = hourlyRate.multiply(new BigDecimal("1.5")).multiply(otHours)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal gross = rate.multiply(daysWorked).add(otPay).setScale(2, RoundingMode.HALF_UP);

        boolean hasEpf = emp.getEpfNumber() != null && !emp.getEpfNumber().isBlank();
        BigDecimal epfEmployee = hasEpf ? gross.multiply(BigDecimal.valueOf(epfEmpRate / 100)).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal epfEmployer = hasEpf ? gross.multiply(BigDecimal.valueOf(epfErRate  / 100)).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal etf         = hasEpf ? gross.multiply(BigDecimal.valueOf(etfRate    / 100)).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        BigDecimal advDed = advanceRepository.totalMonthlyDeductionByEmployee(emp.getId());
        advDed = advDed != null ? advDed.min(gross.subtract(epfEmployee).max(BigDecimal.ZERO)) : BigDecimal.ZERO;

        BigDecimal net = gross.subtract(epfEmployee).subtract(advDed).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDeductions = epfEmployee.add(advDed);
        BigDecimal baseEarning = rate.multiply(daysWorked).setScale(2, RoundingMode.HALF_UP);

        return buildPayslip(run, emp, daysWorked, otHours, gross, totalDeductions, net,
                epfEmployee, epfEmployer, etf, advDed, baseEarning, otPay, BigDecimal.ZERO);
    }

    private Payslip buildPayslip(PayrollRun run, Employee emp,
                                  BigDecimal daysWorked, BigDecimal otHours,
                                  BigDecimal gross, BigDecimal totalDeductions, BigDecimal net,
                                  BigDecimal epfEmployee, BigDecimal epfEmployer, BigDecimal etf,
                                  BigDecimal advDed, BigDecimal baseEarning, BigDecimal otPay, BigDecimal noPay) {
        Payslip ps = new Payslip();
        ps.setPayrollRun(run);
        ps.setEmployeeId(emp.getId());
        ps.setEmpNumber(emp.getEmpNumber());
        ps.setEmpName(emp.getFirstName() + " " + emp.getLastName());
        ps.setPeriodYear(run.getPeriodYear());
        ps.setPeriodMonth(run.getPeriodMonth());
        ps.setDaysWorked(daysWorked);
        ps.setOtHours(otHours);
        ps.setGrossSalary(gross);
        ps.setTotalDeductions(totalDeductions);
        ps.setNetSalary(net);
        ps.setEpfEmployee(epfEmployee);
        ps.setEpfEmployer(epfEmployer);
        ps.setEtf(etf);
        ps.setAdvanceDeduction(advDed);
        ps.setBankName(emp.getBankName());
        ps.setBranch(emp.getBranch());
        ps.setAccountNumber(emp.getAccountNumber());

        int ln = 1;
        String earningLabel = "monthly".equals(run.getRunType()) ? "Basic Salary" : "Daily Wages";
        addLine(ps, ln++, "BASIC", earningLabel, "earning", baseEarning);
        if (otPay.compareTo(BigDecimal.ZERO) > 0) {
            addLine(ps, ln++, "OT_PAY", "OT Pay", "earning", otPay);
        }
        if (noPay.compareTo(BigDecimal.ZERO) > 0) {
            addLine(ps, ln++, "NO_PAY", "No-Pay", "deduction", noPay);
        }
        if (epfEmployee.compareTo(BigDecimal.ZERO) > 0) {
            addLine(ps, ln++, "EPF_EMP", "EPF Employee Deduction", "deduction", epfEmployee);
        }
        if (advDed.compareTo(BigDecimal.ZERO) > 0) {
            addLine(ps, ln, "ADV_DED", "Advance Deduction", "deduction", advDed);
        }

        return ps;
    }

    private void addLine(Payslip ps, int ln, String code, String name, String type, BigDecimal amount) {
        PayslipLine line = new PayslipLine();
        line.setPayslip(ps);
        line.setComponentCode(code);
        line.setComponentName(name);
        line.setComponentType(type);
        line.setAmount(amount);
        line.setLineNumber(ln);
        ps.getLines().add(line);
    }

    private BigDecimal workingDaysInMonth(int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        int total = 0;
        for (int day = 1; day <= ym.lengthOfMonth(); day++) {
            if (LocalDate.of(year, month, day).getDayOfWeek() != DayOfWeek.SUNDAY) {
                total++;
            }
        }
        return BigDecimal.valueOf(total);
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.contains(",") ? "\"" + s + "\"" : s;
    }

    private PayrollRunDto toDto(PayrollRun r) {
        return new PayrollRunDto(r.getId(), r.getRunNumber(), r.getPeriodYear(), r.getPeriodMonth(),
                r.getRunType(), r.getStatus(), r.getTotalGross(), r.getTotalNet(),
                r.getTotalEpfEmployee(), r.getTotalEpfEmployer(), r.getTotalEtf(),
                r.getTotalAdvanceDeduction(), r.getApprovedAt(), r.getPostedAt(), r.getCreatedAt());
    }

    private PayslipDto toPayslipDto(Payslip ps) {
        List<PayslipLineDto> lines = ps.getLines().stream()
                .map(l -> new PayslipLineDto(l.getComponentCode(), l.getComponentName(),
                        l.getComponentType(), l.getAmount(), l.getLineNumber()))
                .toList();
        return new PayslipDto(ps.getId(), ps.getEmployeeId(), ps.getEmpNumber(), ps.getEmpName(),
                ps.getPeriodYear(), ps.getPeriodMonth(), ps.getDaysWorked(), ps.getOtHours(),
                ps.getGrossSalary(), ps.getTotalDeductions(), ps.getNetSalary(),
                ps.getEpfEmployee(), ps.getEpfEmployer(), ps.getEtf(), ps.getAdvanceDeduction(),
                ps.getBankName(), ps.getBranch(), ps.getAccountNumber(), lines);
    }
}
