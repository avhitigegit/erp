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
class EmployeeRegistryIT {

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

    // ── Employee CRUD ─────────────────────────────────────────────────────────

    @Test
    void createEmployee_permanent_success() {
        var req = createReq("Kamal", "Perera", "permanent",
                new BigDecimal("85000"), null);

        var resp = post("/hr/employees", req, EmployeeDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        EmployeeDto dto = resp.getBody();
        assertThat(dto.id()).isNotNull();
        assertThat(dto.empNumber()).startsWith("EMP");
        assertThat(dto.firstName()).isEqualTo("Kamal");
        assertThat(dto.lastName()).isEqualTo("Perera");
        assertThat(dto.fullName()).isEqualTo("Kamal Perera");
        assertThat(dto.type()).isEqualTo("permanent");
        assertThat(dto.basicSalary()).isEqualByComparingTo("85000");
        assertThat(dto.status()).isEqualTo("active");
    }

    @Test
    void createEmployee_casual_success() {
        var req = createReq("Sunil", "Fernando", "casual_daily", null, new BigDecimal("2500"));

        var resp = post("/hr/employees", req, EmployeeDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        EmployeeDto dto = resp.getBody();
        assertThat(dto.type()).isEqualTo("casual_daily");
        assertThat(dto.dailyRate()).isEqualByComparingTo("2500");
        assertThat(dto.basicSalary()).isNull();
    }

    @Test
    void listEmployees_returnsPagedResults() {
        post("/hr/employees", createReq("Amara", "Silva", "permanent", new BigDecimal("70000"), null), EmployeeDto.class);
        post("/hr/employees", createReq("Nimal", "Jayawardena", "contract", new BigDecimal("60000"), null), EmployeeDto.class);

        var resp = get("/hr/employees", new ParameterizedTypeReference<Map<String, Object>>() {});
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("content");
    }

    @Test
    void getEmployee_success() {
        EmployeeDto created = post("/hr/employees",
                createReq("Priya", "Kumari", "permanent", new BigDecimal("55000"), null),
                EmployeeDto.class).getBody();

        var resp = get("/hr/employees/" + created.id(), EmployeeDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().id()).isEqualTo(created.id());
    }

    @Test
    void updateEmployee_updatesDesignation() {
        EmployeeDto created = post("/hr/employees",
                createReq("Asanka", "Dissanayake", "permanent", new BigDecimal("65000"), null),
                EmployeeDto.class).getBody();

        var update = new UpdateEmployeeRequest(
                null, null, null, null, "Senior Manager", null,
                null, null, null, null, null,
                new BigDecimal("75000"), null, null, null, null, null, null, null);

        var resp = put("/hr/employees/" + created.id(), update, EmployeeDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().designation()).isEqualTo("Senior Manager");
        assertThat(resp.getBody().basicSalary()).isEqualByComparingTo("75000");
    }

    @Test
    void terminateEmployee_softDeletes() {
        EmployeeDto created = post("/hr/employees",
                createReq("Chatura", "Bandara", "permanent", new BigDecimal("50000"), null),
                EmployeeDto.class).getBody();

        var resp = delete("/hr/employees/" + created.id());
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // Should not appear in search results after termination (depends on implementation)
        var getResp = get("/hr/employees/" + created.id(), String.class);
        assertThat(getResp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // ── Attendance ────────────────────────────────────────────────────────────

    @Test
    void recordAndGetAttendance() {
        EmployeeDto emp = post("/hr/employees",
                createReq("Dilan", "Madushanka", "casual_daily", null, new BigDecimal("1800")),
                EmployeeDto.class).getBody();

        var attReq = new RecordAttendanceRequest(
                emp.id(), LocalDate.of(2026, 6, 15), "present",
                java.time.LocalTime.of(8, 0), java.time.LocalTime.of(17, 0),
                new BigDecimal("1.5"), null);

        var resp = post("/hr/attendance", attReq, AttendanceDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        AttendanceDto att = resp.getBody();
        assertThat(att.status()).isEqualTo("present");
        assertThat(att.overtimeHours()).isEqualByComparingTo("1.5");
        assertThat(att.employeeName()).isEqualTo("Dilan Madushanka");

        var listResp = get("/hr/attendance?employeeId=" + emp.id() +
                           "&from=2026-06-01&to=2026-06-30",
                new ParameterizedTypeReference<List<AttendanceDto>>() {});
        assertThat(listResp.getBody()).hasSize(1);
    }

    @Test
    void attendanceSummary_correctCounts() {
        EmployeeDto emp = post("/hr/employees",
                createReq("Ehan", "Perera", "casual_daily", null, new BigDecimal("2000")),
                EmployeeDto.class).getBody();

        // Record 3 days
        post("/hr/attendance", new RecordAttendanceRequest(emp.id(), LocalDate.of(2026, 6, 1), "present",
                null, null, BigDecimal.ZERO, null), AttendanceDto.class);
        post("/hr/attendance", new RecordAttendanceRequest(emp.id(), LocalDate.of(2026, 6, 2), "present",
                null, null, BigDecimal.ZERO, null), AttendanceDto.class);
        post("/hr/attendance", new RecordAttendanceRequest(emp.id(), LocalDate.of(2026, 6, 3), "absent",
                null, null, BigDecimal.ZERO, null), AttendanceDto.class);

        var resp = get("/hr/attendance/summary?employeeId=" + emp.id() + "&year=2026&month=6",
                AttendanceSummaryDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().presentDays()).isEqualTo(2);
        assertThat(resp.getBody().absentDays()).isEqualTo(1);
    }

    // ── Leave ─────────────────────────────────────────────────────────────────

    @Test
    void listLeaveTypes_returnsSeedData() {
        var resp = get("/hr/leave-types", new ParameterizedTypeReference<List<LeaveTypeDto>>() {});
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotEmpty();
        assertThat(resp.getBody()).anyMatch(lt -> "AL".equals(lt.code()) && lt.daysPerYear() == 14);
        assertThat(resp.getBody()).anyMatch(lt -> "SL".equals(lt.code()));
        assertThat(resp.getBody()).anyMatch(lt -> "CL".equals(lt.code()));
    }

    @Test
    void leaveBalance_afterGrantingEntitlements() {
        EmployeeDto emp = post("/hr/employees",
                createReq("Fathima", "Nizar", "permanent", new BigDecimal("45000"), null),
                EmployeeDto.class).getBody();

        // Grant entitlements
        post("/hr/employees/" + emp.id() + "/leave-entitlements?year=2026",
                null, String.class);

        var resp = get("/hr/employees/" + emp.id() + "/leave-balance?year=2026",
                new ParameterizedTypeReference<List<LeaveBalanceDto>>() {});
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<LeaveBalanceDto> balances = resp.getBody();
        assertThat(balances).isNotEmpty();
        assertThat(balances).anyMatch(b -> "AL".equals(b.leaveTypeCode())
                && b.entitled().compareTo(new BigDecimal("14")) == 0
                && b.used().compareTo(BigDecimal.ZERO) == 0);
    }

    // ── Salary advance ────────────────────────────────────────────────────────

    @Test
    void submitAndGetSalaryAdvance() {
        EmployeeDto emp = post("/hr/employees",
                createReq("Gihan", "Rathnayake", "permanent", new BigDecimal("60000"), null),
                EmployeeDto.class).getBody();

        var req = new SubmitAdvanceRequest(emp.id(), new BigDecimal("15000"),
                LocalDate.now(), "Medical emergency", new BigDecimal("5000"));

        var resp = post("/hr/salary-advances", req, SalaryAdvanceDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        SalaryAdvanceDto advance = resp.getBody();
        assertThat(advance.id()).isNotNull();
        assertThat(advance.amount()).isEqualByComparingTo("15000");
        assertThat(advance.monthlyDeduction()).isEqualByComparingTo("5000");
        assertThat(advance.employeeName()).isEqualTo("Gihan Rathnayake");

        var getResp = get("/hr/salary-advances/" + advance.id(), SalaryAdvanceDto.class);
        assertThat(getResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ── Access control ────────────────────────────────────────────────────────

    @Test
    void employeesEndpoint_withoutToken_returns403() {
        var resp = restTemplate.getForEntity("/hr/employees", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private CreateEmployeeRequest createReq(String first, String last, String type,
                                             BigDecimal basicSalary, BigDecimal dailyRate) {
        return new CreateEmployeeRequest(
                first, last, null, type, null, null, null,
                LocalDate.now(), null, null, null, null,
                basicSalary, dailyRate, null, null, null, null, null);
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

    private <T> ResponseEntity<T> put(String path, Object body, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.PUT, new HttpEntity<>(body, authHeaders()), type);
    }

    private <T> ResponseEntity<T> get(String path, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authHeaders()), type);
    }

    private <T> ResponseEntity<T> get(String path, ParameterizedTypeReference<T> type) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authHeaders()), type);
    }

    private ResponseEntity<Void> delete(String path) {
        return restTemplate.exchange(path, HttpMethod.DELETE, new HttpEntity<>(authHeaders()), Void.class);
    }
}
