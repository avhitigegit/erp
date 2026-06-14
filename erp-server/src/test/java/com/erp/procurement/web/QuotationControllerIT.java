package com.erp.procurement.web;

import com.erp.inventory.api.ItemDto;
import com.erp.inventory.web.dto.CreateItemRequest;
import com.erp.platform.web.dto.AssignRolesRequest;
import com.erp.platform.web.dto.LoginRequest;
import com.erp.platform.web.dto.LoginResponse;
import com.erp.procurement.web.dto.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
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
class QuotationControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;

    // Shared test fixtures created in @BeforeEach
    private UUID itemId;
    private UUID supplierId1;
    private UUID supplierId2;
    private UUID approvedPrId;
    private UUID prLineId;

    @BeforeEach
    void setup() {
        var loginResp = restTemplate.postForEntity(
                "/auth/login", new LoginRequest("admin", "Admin@1234"), LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = loginResp.getBody().accessToken();

        String uid = UUID.randomUUID().toString().substring(0, 6);

        // Create an item
        var itemResp = post("/inventory/items",
                new CreateItemRequest("QT-ITM-" + uid, "Quotation Test Item " + uid, null, "pcs", null),
                ItemDto.class);
        itemId = itemResp.getBody().id();

        // Create two suppliers
        supplierId1 = createSupplier("QT-SUP1-" + uid).id();
        supplierId2 = createSupplier("QT-SUP2-" + uid).id();

        // Create PR with one line
        var prResp = post("/procurement/requisitions",
                new CreatePRRequest(null, LocalDate.now().plusDays(14),
                        "Quotation test purpose", null,
                        List.of(new PRLineRequest(itemId, new BigDecimal("20"), "pcs",
                                new BigDecimal("100"), null))),
                PRDetailDto.class);
        assertThat(prResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        approvedPrId = prResp.getBody().id();
        prLineId = prResp.getBody().lines().get(0).id();

        // Submit PR → pending_approval, then approve it via approval endpoint
        post("/procurement/requisitions/" + approvedPrId + "/submit", null, PRDetailDto.class);

        // Admin approves (admin has System Admin role which covers PRs above 500k;
        // our PR total is 20*100=2000 → step 1 requires Procurement Manager role).
        // Admin doesn't have Procurement Manager role → approve call may fail.
        // Instead, directly cancel and re-create as a workaround isn't clean.
        // We'll use the DB-seeded approval workflow and approve via approvals API.
        // But since admin doesn't have the Procurement Manager role, we need to
        // assign that role to admin or create a user with that role.
        // Simplest: assign Procurement Manager role to admin user via role API.
        assignProcurementManagerRoleToAdmin();

        // Find instance ID from the PR detail and approve it
        var prDetail = get("/procurement/requisitions/" + approvedPrId, PRDetailDto.class).getBody();
        UUID instanceId = prDetail.approvalInstanceId();

        post("/approvals/" + instanceId + "/approve",
                new ApprovalDecisionBody("Approved for testing"), String.class);
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private HttpHeaders authHeaders() {
        var h = new HttpHeaders();
        h.setBearerAuth(adminToken);
        h.setContentType(MediaType.APPLICATION_JSON);
        return h;
    }

    private <T> ResponseEntity<T> get(String path, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authHeaders()), type);
    }

    private <T> ResponseEntity<T> post(String path, Object body, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.POST, new HttpEntity<>(body, authHeaders()), type);
    }

    private <T> ResponseEntity<T> put(String path, Object body, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.PUT, new HttpEntity<>(body, authHeaders()), type);
    }

    private ResponseEntity<Void> delete(String path) {
        return restTemplate.exchange(path, HttpMethod.DELETE, new HttpEntity<>(authHeaders()), Void.class);
    }

    private SupplierDto createSupplier(String code) {
        var req = new CreateSupplierRequest(code, "Supplier " + code,
                "Contact", "+94711234567", code + "@test.lk",
                "Address", "cash", null, null, null);
        return post("/procurement/suppliers", req, SupplierDto.class).getBody();
    }

    private void assignProcurementManagerRoleToAdmin() {
        // Admin user: 00000000-0000-0000-0000-000000000100
        // System Admin role: 00000000-0000-0000-0000-000000000010 (keep existing)
        // Procurement Manager role: 00000000-0000-0000-0000-000000000011 (add for approval step 1)
        // assignRoles replaces all roles, so include both to retain System Admin permissions
        var req = new AssignRolesRequest(List.of(
                UUID.fromString("00000000-0000-0000-0000-000000000010"),
                UUID.fromString("00000000-0000-0000-0000-000000000011")));
        post("/platform/users/00000000-0000-0000-0000-000000000100/roles", req, String.class);
    }

    private CreateQuotationRequest quotationRequest(UUID supplierId, BigDecimal unitPrice) {
        return new CreateQuotationRequest(
                supplierId, LocalDate.now(), LocalDate.now().plusDays(30),
                "cash", null, null,
                List.of(new QuotationLineRequest(prLineId, unitPrice, null)));
    }

    record ApprovalDecisionBody(String comment) {}

    // ── tests ──────────────────────────────────────────────────────────────────

    @Test
    void addQuotation_approvedPR_returns201() {
        var resp = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("95.00")), QuotationDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        QuotationDto body = resp.getBody();
        assertThat(body.supplierId()).isEqualTo(supplierId1);
        assertThat(body.paymentTerms()).isEqualTo("cash");
        assertThat(body.lines()).hasSize(1);
        assertThat(body.lines().get(0).unitPrice()).isEqualByComparingTo(new BigDecimal("95.00"));
    }

    @Test
    void addQuotation_prTransitionsToRfqInProgress() {
        post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("90.00")), QuotationDto.class);

        var prResp = get("/procurement/requisitions/" + approvedPrId, PRDetailDto.class);
        assertThat(prResp.getBody().status()).isEqualTo("rfq_in_progress");
    }

    @Test
    void addQuotation_draftPR_returns400() {
        // Create a fresh draft PR (not submitted/approved)
        String uid = UUID.randomUUID().toString().substring(0, 6);
        var draftItem = post("/inventory/items",
                new CreateItemRequest("DRAFT-" + uid, "Draft Item " + uid, null, "kg", null),
                ItemDto.class).getBody();
        var draftPr = post("/procurement/requisitions",
                new CreatePRRequest(null, LocalDate.now().plusDays(7), "Draft PR", null,
                        List.of(new PRLineRequest(draftItem.id(), BigDecimal.ONE, "kg", null, null))),
                PRDetailDto.class).getBody();

        var resp = post("/procurement/requisitions/" + draftPr.id() + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("50.00")), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void updateQuotation_changesNotes_returns200() {
        var created = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("80.00")), QuotationDto.class).getBody();

        var updateReq = new UpdateQuotationRequest(null, null, null, null, "Updated notes", null);
        var resp = put("/procurement/quotations/" + created.id(), updateReq, QuotationDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().notes()).isEqualTo("Updated notes");
    }

    @Test
    void deleteQuotation_beforeSelection_returns204() {
        var created = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("75.00")), QuotationDto.class).getBody();

        assertThat(delete("/procurement/quotations/" + created.id()).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
    }

    @Test
    void getQuotationComparison_twoSuppliers_marksLowest() {
        post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("110.00")), QuotationDto.class);
        post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId2, new BigDecimal("95.00")), QuotationDto.class);

        var resp = get("/procurement/requisitions/" + approvedPrId + "/quotation-comparison",
                QuotationComparisonDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        QuotationComparisonDto comparison = resp.getBody();
        assertThat(comparison.requisitionId()).isEqualTo(approvedPrId);
        assertThat(comparison.lines()).hasSize(1);

        var line = comparison.lines().get(0);
        assertThat(line.quotations()).hasSize(2);

        // The 95.00 quotation should be marked as lowest
        var lowestEntries = line.quotations().stream().filter(ComparisonQuotationDto::isLowest).toList();
        assertThat(lowestEntries).hasSize(1);
        assertThat(lowestEntries.get(0).unitPrice()).isEqualByComparingTo(new BigDecimal("95.00"));
    }

    @Test
    void selectLowestQuotation_noJustificationNeeded_returns200() {
        var q1 = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("120.00")), QuotationDto.class).getBody();
        var q2 = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId2, new BigDecimal("100.00")), QuotationDto.class).getBody();

        // q2 is cheapest — select it without justification
        var resp = post("/procurement/requisitions/" + approvedPrId + "/select-quotation",
                new SelectQuotationRequest(q2.id(), null), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void selectNonLowestQuotation_withoutJustification_returns409() {
        var q1 = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("150.00")), QuotationDto.class).getBody();
        post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId2, new BigDecimal("100.00")), QuotationDto.class);

        // q1 is more expensive — selecting it without justification should fail
        var resp = post("/procurement/requisitions/" + approvedPrId + "/select-quotation",
                new SelectQuotationRequest(q1.id(), null), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void selectNonLowestQuotation_withJustification_returns200() {
        var q1 = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("150.00")), QuotationDto.class).getBody();
        post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId2, new BigDecimal("100.00")), QuotationDto.class);

        var resp = post("/procurement/requisitions/" + approvedPrId + "/select-quotation",
                new SelectQuotationRequest(q1.id(), "Preferred supplier with better delivery terms"),
                String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void selectQuotation_twice_returns400() {
        var q1 = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("100.00")), QuotationDto.class).getBody();

        post("/procurement/requisitions/" + approvedPrId + "/select-quotation",
                new SelectQuotationRequest(q1.id(), null), String.class);

        var resp = post("/procurement/requisitions/" + approvedPrId + "/select-quotation",
                new SelectQuotationRequest(q1.id(), null), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void deleteQuotation_afterSelection_returns400() {
        var q1 = post("/procurement/requisitions/" + approvedPrId + "/quotations",
                quotationRequest(supplierId1, new BigDecimal("90.00")), QuotationDto.class).getBody();

        post("/procurement/requisitions/" + approvedPrId + "/select-quotation",
                new SelectQuotationRequest(q1.id(), null), String.class);

        assertThat(delete("/procurement/quotations/" + q1.id()).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void accessWithoutToken_returns403() {
        assertThat(restTemplate.getForEntity(
                "/procurement/requisitions/" + approvedPrId + "/quotation-comparison", String.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
