package com.erp.hr.web;

import com.erp.hr.web.dto.*;
import com.erp.platform.web.dto.LoginRequest;
import com.erp.platform.web.dto.LoginResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class PayrollIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TestRestTemplate restTemplate;

    private String adminToken;

    @BeforeEach
    void login() {
        var resp = restTemplate.postForEntity(
                "/auth/login", new LoginRequest("admin", "Admin@1234"), LoginResponse.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = resp.getBody().accessToken();
    }

    // ── Create and calculate monthly payroll run ──────────────────────────────

    @Test
    void createAndCalculate_monthlyRun_success() {
        // Create a permanent employee
        EmployeeDto emp = post("/hr/employees",
                empReq("Nimal", "Silva", "permanent", new BigDecimal("80000"), null),
                EmployeeDto.class).getBody();
        assertThat(emp.id()).isNotNull();

        // Record attendance for June 2026 (a few present days)
        LocalDate june1 = LocalDate.of(2026, 6, 1);
        for (int i = 0; i < 20; i++) {
            LocalDate date = june1.plusDays(i);
            if (date.getDayOfWeek() != java.time.DayOfWeek.SUNDAY) {
                var attReq = new RecordAttendanceRequest(emp.id(), date, "present",
                        java.time.LocalTime.of(8, 0), java.time.LocalTime.of(17, 0),
                        BigDecimal.ZERO, null);
                post("/hr/attendance", attReq, AttendanceDto.class);
            }
        }

        // Create payroll run
        var createResp = post("/hr/payroll-runs",
                new CreatePayrollRunRequest(2026, 6, "monthly"), PayrollRunDto.class);
        assertThat(createResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        PayrollRunDto run = createResp.getBody();
        assertThat(run.id()).isNotNull();
        assertThat(run.runNumber()).startsWith("PAY-RUN");
        assertThat(run.status()).isEqualTo("draft");
        assertThat(run.runType()).isEqualTo("monthly");

        // Calculate
        var calcResp = post("/hr/payroll-runs/" + run.id() + "/calculate", null, PayrollRunDto.class);
        assertThat(calcResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        PayrollRunDto calculated = calcResp.getBody();
        assertThat(calculated.status()).isEqualTo("draft");
        assertThat(calculated.totalGross()).isPositive();
        // Gross ≤ basic (no absences should give exactly basic or close)
        assertThat(calculated.totalGross()).isLessThanOrEqualTo(new BigDecimal("80000.01"));
        assertThat(calculated.totalEpfEmployee()).isPositive();
        assertThat(calculated.totalEpfEmployer()).isPositive();
        assertThat(calculated.totalEtf()).isPositive();

        // Get payslips
        var payslipsResp = get("/hr/payroll-runs/" + run.id() + "/payslips",
                new ParameterizedTypeReference<List<PayslipDto>>() {});
        assertThat(payslipsResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<PayslipDto> payslips = payslipsResp.getBody();
        assertThat(payslips).isNotEmpty();
        PayslipDto slip = payslips.get(0);
        assertThat(slip.empName()).isEqualTo("Nimal Silva");
        assertThat(slip.grossSalary()).isPositive();
        assertThat(slip.netSalary()).isPositive();
        assertThat(slip.lines()).isNotEmpty();
        assertThat(slip.lines()).anyMatch(l -> "BASIC".equals(l.componentCode()) && l.amount().compareTo(BigDecimal.ZERO) > 0);
    }

    // ── Full lifecycle: create → calculate → approve → post → mark-paid ──────

    @Test
    void fullPayrollLifecycle_daily_wage() {
        // Create casual worker
        EmployeeDto emp = post("/hr/employees",
                empReq("Perera", "Weerasekara", "casual_daily", null, new BigDecimal("3000")),
                EmployeeDto.class).getBody();

        // Record 15 present days in May 2026
        for (int i = 0; i < 15; i++) {
            LocalDate date = LocalDate.of(2026, 5, i + 1);
            var attReq = new RecordAttendanceRequest(emp.id(), date, "present",
                    java.time.LocalTime.of(7, 0), java.time.LocalTime.of(16, 0),
                    BigDecimal.ZERO, null);
            post("/hr/attendance", attReq, AttendanceDto.class);
        }

        // Create daily_wage run
        PayrollRunDto run = post("/hr/payroll-runs",
                new CreatePayrollRunRequest(2026, 5, "daily_wage"), PayrollRunDto.class).getBody();

        // Calculate
        PayrollRunDto calc = post("/hr/payroll-runs/" + run.id() + "/calculate",
                null, PayrollRunDto.class).getBody();
        assertThat(calc.totalGross()).isEqualByComparingTo("45000.00"); // 3000 * 15

        // Approve
        PayrollRunDto approved = post("/hr/payroll-runs/" + run.id() + "/approve",
                null, PayrollRunDto.class).getBody();
        assertThat(approved.status()).isEqualTo("approved");
        assertThat(approved.approvedAt()).isNotNull();

        // Post (triggers PayrollRunPostedEvent → finance journal)
        PayrollRunDto posted = post("/hr/payroll-runs/" + run.id() + "/post",
                null, PayrollRunDto.class).getBody();
        assertThat(posted.status()).isEqualTo("posted");
        assertThat(posted.postedAt()).isNotNull();

        // Mark paid
        PayrollRunDto paid = post("/hr/payroll-runs/" + run.id() + "/mark-paid",
                null, PayrollRunDto.class).getBody();
        assertThat(paid.status()).isEqualTo("paid");
    }

    // ── Bank transfer file ────────────────────────────────────────────────────

    @Test
    void getBankFile_returnsCsv() {
        EmployeeDto emp = post("/hr/employees",
                empReqWithBank("Amali", "Fernando", "permanent",
                        new BigDecimal("50000"), "BOC", "Colombo", "123456789"),
                EmployeeDto.class).getBody();

        PayrollRunDto run = post("/hr/payroll-runs",
                new CreatePayrollRunRequest(2026, 4, "monthly"), PayrollRunDto.class).getBody();

        post("/hr/payroll-runs/" + run.id() + "/calculate", null, PayrollRunDto.class);

        var bankLinesResp = get("/hr/payroll-runs/" + run.id() + "/bank-transfer-lines",
                new ParameterizedTypeReference<List<BankTransferLineDto>>() {});
        assertThat(bankLinesResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<BankTransferLineDto> lines = bankLinesResp.getBody();
        assertThat(lines).anyMatch(l -> "123456789".equals(l.accountNumber()));

        var csvResp = get("/hr/payroll-runs/" + run.id() + "/bank-file", byte[].class);
        assertThat(csvResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        String csv = new String(csvResp.getBody(), java.nio.charset.StandardCharsets.UTF_8);
        assertThat(csv).contains("emp_number").contains("123456789");
    }

    // ── Duplicate run prevention ──────────────────────────────────────────────

    @Test
    void createRun_duplicatePeriodAndType_returns400() {
        post("/hr/payroll-runs", new CreatePayrollRunRequest(2026, 3, "monthly"), PayrollRunDto.class);

        var resp = post("/hr/payroll-runs",
                new CreatePayrollRunRequest(2026, 3, "monthly"), String.class);
        assertThat(resp.getStatusCode().is4xxClientError()).isTrue();
    }

    // ── Access control ────────────────────────────────────────────────────────

    @Test
    void payrollEndpoint_withoutToken_returns403() {
        var resp = restTemplate.getForEntity("/hr/payroll-runs", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private CreateEmployeeRequest empReq(String first, String last, String type,
                                          BigDecimal basic, BigDecimal daily) {
        return new CreateEmployeeRequest(
                first, last, null, type, null, null, null,
                LocalDate.now(), null, null, null, null,
                basic, daily, null, null, null, null, null);
    }

    private CreateEmployeeRequest empReqWithBank(String first, String last, String type,
                                                   BigDecimal basic,
                                                   String bank, String branch, String account) {
        return new CreateEmployeeRequest(
                first, last, null, type, null, null, null,
                LocalDate.now(), null, bank, branch, account,
                basic, null, null, null, null, null, null);
    }

    private HttpHeaders authHeaders() {
        var h = new HttpHeaders();
        h.setBearerAuth(adminToken);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    private <T> ResponseEntity<T> post(String path, Object body, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.POST, new HttpEntity<>(body, authHeaders()), type);
    }

    private <T> ResponseEntity<T> get(String path, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authHeaders()), type);
    }

    private <T> ResponseEntity<T> get(String path, ParameterizedTypeReference<T> type) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authHeaders()), type);
    }
}
