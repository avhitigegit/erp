package com.erp.finance.web;

import com.erp.finance.web.dto.*;
import com.erp.platform.web.dto.AssignRolesRequest;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class PettyCashIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;

    record ApprovalBody(String comment) {}

    @BeforeEach
    void setup() {
        var loginResp = restTemplate.postForEntity(
                "/auth/login", new LoginRequest("admin", "Admin@1234"), LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = loginResp.getBody().accessToken();

        post("/platform/users/00000000-0000-0000-0000-000000000100/roles",
                new AssignRolesRequest(List.of(
                        UUID.fromString("00000000-0000-0000-0000-000000000010"),
                        UUID.fromString("00000000-0000-0000-0000-000000000012"))),
                String.class);
    }

    // ── Float CRUD ─────────────────────────────────────────────────────────────

    @Test
    void createFloat_success() {
        var resp = post("/finance/petty-cash/floats",
                new CreateFloatRequest(UUID.randomUUID(), "John Doe", new BigDecimal("50000.00")),
                FloatDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        FloatDto dto = resp.getBody();
        assertThat(dto.id()).isNotNull();
        assertThat(dto.currentBalance()).isEqualByComparingTo(new BigDecimal("50000.00"));
        assertThat(dto.status()).isEqualTo("active");
    }

    @Test
    void listFloats_returnsCreatedFloats() {
        post("/finance/petty-cash/floats",
                new CreateFloatRequest(UUID.randomUUID(), "Alice", new BigDecimal("10000.00")),
                FloatDto.class);

        var resp = restTemplate.exchange("/finance/petty-cash/floats", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<FloatDto>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotEmpty();
    }

    @Test
    void getFloat_returnsFloatWithPendingVouchers() {
        FloatDto created = post("/finance/petty-cash/floats",
                new CreateFloatRequest(UUID.randomUUID(), "Bob", new BigDecimal("20000.00")),
                FloatDto.class).getBody();

        // Create a voucher (will be pending_approval)
        post("/finance/petty-cash/floats/" + created.id() + "/vouchers",
                new CreateVoucherRequest(LocalDate.now(), "Office Supplies Ltd", null, null,
                        new BigDecimal("500.00"), "Office supplies purchase", null),
                VoucherDetailDto.class);

        var resp = restTemplate.exchange(
                "/finance/petty-cash/floats/" + created.id(),
                HttpMethod.GET, new HttpEntity<>(authHeaders()), FloatDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().pendingVouchers()).hasSize(1);
    }

    // ── Voucher lifecycle ──────────────────────────────────────────────────────

    @Test
    void createVoucher_returnsPendingApproval() {
        FloatDto pf = createFloat("PCH-TEST-1", new BigDecimal("10000.00"));

        var resp = post("/finance/petty-cash/floats/" + pf.id() + "/vouchers",
                new CreateVoucherRequest(LocalDate.now(), "Hardware Store", null, null,
                        new BigDecimal("1500.00"), "Cement bags", null),
                VoucherDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        VoucherDetailDto v = resp.getBody();
        assertThat(v.status()).isEqualTo("pending_approval");
        assertThat(v.voucherNumber()).startsWith("PCH");
        assertThat(v.approvalInstanceId()).isNotNull();
    }

    @Test
    void createVoucher_exceedsBalance_returns400() {
        FloatDto pf = createFloat("PCH-TEST-2", new BigDecimal("5000.00"));

        var resp = post("/finance/petty-cash/floats/" + pf.id() + "/vouchers",
                new CreateVoucherRequest(LocalDate.now(), "Expensive Vendor", null, null,
                        new BigDecimal("9000.00"), "Too expensive", null),
                String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void approveVoucher_deductsBalanceAndPostsJournal() {
        FloatDto pf = createFloat("PCH-TEST-3", new BigDecimal("10000.00"));

        VoucherDetailDto voucher = post("/finance/petty-cash/floats/" + pf.id() + "/vouchers",
                new CreateVoucherRequest(LocalDate.now(), "Fuel Station", null, null,
                        new BigDecimal("2000.00"), "Fuel for vehicles", null),
                VoucherDetailDto.class).getBody();

        // Approve via approval engine
        post("/approvals/" + voucher.approvalInstanceId() + "/approve",
                new ApprovalBody("Approved"), String.class);

        // Float balance should be deducted
        FloatDto updated = restTemplate.exchange(
                "/finance/petty-cash/floats/" + pf.id(),
                HttpMethod.GET, new HttpEntity<>(authHeaders()), FloatDto.class).getBody();
        assertThat(updated.currentBalance()).isEqualByComparingTo(new BigDecimal("8000.00"));

        // Voucher status should be approved
        List<VoucherSummaryDto> vouchers = restTemplate.exchange(
                "/finance/petty-cash/floats/" + pf.id() + "/vouchers",
                HttpMethod.GET, new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<VoucherSummaryDto>>() {}).getBody();
        assertThat(vouchers).anyMatch(v -> v.id().equals(voucher.id()) && "approved".equals(v.status()));
    }

    @Test
    void rejectVoucher_setsStatusRejected() {
        FloatDto pf = createFloat("PCH-TEST-4", new BigDecimal("10000.00"));

        VoucherDetailDto voucher = post("/finance/petty-cash/floats/" + pf.id() + "/vouchers",
                new CreateVoucherRequest(LocalDate.now(), "Unknown Vendor", null, null,
                        new BigDecimal("500.00"), "Suspicious purchase", null),
                VoucherDetailDto.class).getBody();

        post("/approvals/" + voucher.approvalInstanceId() + "/reject",
                new ApprovalBody("Insufficient justification"), String.class);

        List<VoucherSummaryDto> vouchers = restTemplate.exchange(
                "/finance/petty-cash/floats/" + pf.id() + "/vouchers",
                HttpMethod.GET, new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<VoucherSummaryDto>>() {}).getBody();
        assertThat(vouchers).anyMatch(v -> v.id().equals(voucher.id()) && "rejected".equals(v.status()));
    }

    @Test
    void voidPendingVoucher_success() {
        FloatDto pf = createFloat("PCH-TEST-5", new BigDecimal("10000.00"));

        VoucherDetailDto voucher = post("/finance/petty-cash/floats/" + pf.id() + "/vouchers",
                new CreateVoucherRequest(LocalDate.now(), "Some Vendor", null, null,
                        new BigDecimal("300.00"), "Test void", null),
                VoucherDetailDto.class).getBody();

        var resp = post("/finance/petty-cash/vouchers/" + voucher.id() + "/void",
                "\"cancelled by user\"", VoucherDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("voided");
    }

    // ── Replenishment ──────────────────────────────────────────────────────────

    @Test
    void requestReplenishment_balanceAboveThreshold_returns400() {
        FloatDto pf = createFloat("PCH-TEST-6", new BigDecimal("10000.00"));

        // Balance is 100% — above 20% threshold
        var resp = post("/finance/petty-cash/floats/" + pf.id() + "/replenishment-request",
                null, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void requestAndCompleteReplenishment_fromBank_success() {
        FloatDto pf = createFloat("PCH-TEST-7", new BigDecimal("10000.00"));

        // Drain balance below 20% threshold by approving vouchers
        VoucherDetailDto v1 = post("/finance/petty-cash/floats/" + pf.id() + "/vouchers",
                new CreateVoucherRequest(LocalDate.now(), "Vendor A", null, null,
                        new BigDecimal("8500.00"), "Large purchase", null),
                VoucherDetailDto.class).getBody();
        post("/approvals/" + v1.approvalInstanceId() + "/approve",
                new ApprovalBody("ok"), String.class);

        // Now balance = 1500 (15% < 20% threshold of 2000)
        // Request replenishment
        var repResp = post("/finance/petty-cash/floats/" + pf.id() + "/replenishment-request",
                null, ReplenishmentDto.class);
        assertThat(repResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ReplenishmentDto replenishment = repResp.getBody();
        assertThat(replenishment.status()).isEqualTo("pending");
        assertThat(replenishment.amount()).isEqualByComparingTo(new BigDecimal("8500.00"));

        // Complete replenishment from bank
        var completeResp = post("/finance/petty-cash/replenishments/" + replenishment.id() + "/complete",
                new CompleteReplenishmentRequest("bank", null),
                ReplenishmentDto.class);
        assertThat(completeResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(completeResp.getBody().status()).isEqualTo("completed");

        // Float balance restored to full limit
        FloatDto updated = restTemplate.exchange(
                "/finance/petty-cash/floats/" + pf.id(),
                HttpMethod.GET, new HttpEntity<>(authHeaders()), FloatDto.class).getBody();
        assertThat(updated.currentBalance()).isEqualByComparingTo(new BigDecimal("10000.00"));
    }

    // ── Access control ─────────────────────────────────────────────────────────

    @Test
    void accessWithoutToken_returns403() {
        var resp = restTemplate.getForEntity("/finance/petty-cash/floats", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private FloatDto createFloat(String custodianName, BigDecimal limit) {
        return post("/finance/petty-cash/floats",
                new CreateFloatRequest(UUID.randomUUID(), custodianName, limit),
                FloatDto.class).getBody();
    }

    private HttpHeaders authHeaders() {
        var h = new HttpHeaders();
        h.setBearerAuth(adminToken);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    private <T> ResponseEntity<T> post(String path, Object body, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.POST,
                new HttpEntity<>(body, authHeaders()), type);
    }
}
