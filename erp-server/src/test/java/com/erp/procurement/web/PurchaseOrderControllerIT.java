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
class PurchaseOrderControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;

    private UUID itemId;
    private UUID supplierId;
    // A PR that has gone through the full flow: approved → rfq_in_progress → quotation selected
    private UUID selectedPrId;
    private UUID selectedPrLineId;

    @BeforeEach
    void setup() {
        var loginResp = restTemplate.postForEntity(
                "/auth/login", new LoginRequest("admin", "Admin@1234"), LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = loginResp.getBody().accessToken();

        // Give admin both System Admin + Procurement Manager roles so approvals work
        post("/platform/users/00000000-0000-0000-0000-000000000100/roles",
                new AssignRolesRequest(List.of(
                        UUID.fromString("00000000-0000-0000-0000-000000000010"),
                        UUID.fromString("00000000-0000-0000-0000-000000000011"))),
                String.class);

        String uid = UUID.randomUUID().toString().substring(0, 6);

        // Create item
        itemId = post("/inventory/items",
                new CreateItemRequest("PO-ITM-" + uid, "PO Test Item " + uid, null, "pcs", null),
                ItemDto.class).getBody().id();

        // Create supplier
        supplierId = post("/procurement/suppliers",
                new CreateSupplierRequest("PO-SUP-" + uid, "PO Supplier " + uid,
                        "Contact", "+94711234567", uid + "@test.lk",
                        "Addr", "cash", null, null, null),
                SupplierDto.class).getBody().id();

        // Create PR → submit → approve → add quotation → select quotation
        selectedPrId = setupApprovedPRWithSelectedQuotation(uid);
    }

    private UUID setupApprovedPRWithSelectedQuotation(String uid) {
        // 1. Create PR
        var prResp = post("/procurement/requisitions",
                new CreatePRRequest(null, LocalDate.now().plusDays(14),
                        "PO test", null,
                        List.of(new PRLineRequest(itemId, new BigDecimal("5"), "pcs",
                                new BigDecimal("1000"), null))),
                PRDetailDto.class);
        UUID prId = prResp.getBody().id();
        selectedPrLineId = prResp.getBody().lines().get(0).id();

        // 2. Submit → pending_approval
        post("/procurement/requisitions/" + prId + "/submit", null, PRDetailDto.class);

        // 3. Approve via approval API
        UUID instanceId = get("/procurement/requisitions/" + prId, PRDetailDto.class)
                .getBody().approvalInstanceId();
        post("/approvals/" + instanceId + "/approve",
                new ApprovalDecisionBody("OK"), String.class);

        // 4. Add quotation
        var quotation = post("/procurement/requisitions/" + prId + "/quotations",
                new CreateQuotationRequest(supplierId, LocalDate.now(),
                        LocalDate.now().plusDays(30), "cash", null, null,
                        List.of(new QuotationLineRequest(selectedPrLineId,
                                new BigDecimal("950.00"), null))),
                QuotationDto.class).getBody();

        // 5. Select quotation
        post("/procurement/requisitions/" + prId + "/select-quotation",
                new SelectQuotationRequest(quotation.id(), null), String.class);

        return prId;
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

    private ResponseEntity<Void> delete(String path) {
        return restTemplate.exchange(path, HttpMethod.DELETE, new HttpEntity<>(authHeaders()), Void.class);
    }

    record ApprovalDecisionBody(String comment) {}

    // ── from-quotation tests ───────────────────────────────────────────────────

    @Test
    void createPOFromQuotation_returns201WithCorrectData() {
        var resp = post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(selectedPrId, LocalDate.now().plusDays(21), null),
                PODetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        PODetailDto body = resp.getBody();
        assertThat(body.poNumber()).isNotBlank();
        assertThat(body.status()).isEqualTo("draft");
        assertThat(body.supplierId()).isEqualTo(supplierId);
        assertThat(body.requisitionId()).isEqualTo(selectedPrId);
        assertThat(body.isDirectPurchase()).isFalse();
        assertThat(body.lines()).hasSize(1);
        assertThat(body.lines().get(0).unitPrice()).isEqualByComparingTo(new BigDecimal("950.00"));
        assertThat(body.totalAmount()).isEqualByComparingTo(new BigDecimal("4750.00")); // 5 * 950
    }

    @Test
    void createPOFromQuotation_prStatusBecomesPoRaised() {
        post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(selectedPrId, null, null), PODetailDto.class);

        var pr = get("/procurement/requisitions/" + selectedPrId, PRDetailDto.class).getBody();
        assertThat(pr.status()).isEqualTo("po_raised");
    }

    @Test
    void createPOFromQuotation_noSelection_returns400() {
        // Create a fresh approved PR without selecting a quotation
        String uid = UUID.randomUUID().toString().substring(0, 6);
        UUID freshItem = post("/inventory/items",
                new CreateItemRequest("PO-FRH-" + uid, "Fresh " + uid, null, "kg", null),
                ItemDto.class).getBody().id();
        var pr = post("/procurement/requisitions",
                new CreatePRRequest(null, LocalDate.now().plusDays(7), "Fresh PR", null,
                        List.of(new PRLineRequest(freshItem, BigDecimal.ONE, "kg", null, null))),
                PRDetailDto.class).getBody();
        post("/procurement/requisitions/" + pr.id() + "/submit", null, PRDetailDto.class);
        UUID instanceId = get("/procurement/requisitions/" + pr.id(), PRDetailDto.class)
                .getBody().approvalInstanceId();
        post("/approvals/" + instanceId + "/approve",
                new ApprovalDecisionBody("OK"), String.class);
        // No quotation selected

        var resp = post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(pr.id(), null, null), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    // ── direct PO tests ────────────────────────────────────────────────────────

    @Test
    void createDirectPO_belowThreshold_returns201() {
        var resp = post("/procurement/purchase-orders/direct",
                new CreateDirectPORequest(supplierId, LocalDate.now(), null, "cash", null, "urgent",
                        List.of(new POLineRequest(itemId, new BigDecimal("2"), new BigDecimal("1000"), "pcs"))),
                PODetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        PODetailDto body = resp.getBody();
        assertThat(body.isDirectPurchase()).isTrue();
        assertThat(body.totalAmount()).isEqualByComparingTo(new BigDecimal("2000.00"));
        assertThat(body.status()).isEqualTo("draft");
    }

    @Test
    void createDirectPO_aboveThreshold_returns409() {
        // Threshold is 25000; 3 * 10000 = 30000 > 25000
        var resp = post("/procurement/purchase-orders/direct",
                new CreateDirectPORequest(supplierId, LocalDate.now(), null, "cash", null, null,
                        List.of(new POLineRequest(itemId, new BigDecimal("3"), new BigDecimal("10000"), "pcs"))),
                String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    // ── get / list tests ───────────────────────────────────────────────────────

    @Test
    void getPO_byId_returns200() {
        var created = post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(selectedPrId, null, null), PODetailDto.class).getBody();

        var resp = get("/procurement/purchase-orders/" + created.id(), PODetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().id()).isEqualTo(created.id());
    }

    @Test
    void getPO_unknownId_returns404() {
        assertThat(get("/procurement/purchase-orders/" + UUID.randomUUID(), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void listPOs_returnsCreatedPO() {
        post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(selectedPrId, null, null), PODetailDto.class);

        var resp = restTemplate.exchange(
                "/procurement/purchase-orders",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("content");
    }

    // ── issue / cancel tests ───────────────────────────────────────────────────

    @Test
    void issuePO_draftPO_returnsIssued() {
        var created = post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(selectedPrId, null, null), PODetailDto.class).getBody();

        var resp = post("/procurement/purchase-orders/" + created.id() + "/issue", null, PODetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("issued");
    }

    @Test
    void issuePO_alreadyIssued_returns400() {
        var created = post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(selectedPrId, null, null), PODetailDto.class).getBody();
        post("/procurement/purchase-orders/" + created.id() + "/issue", null, PODetailDto.class);

        var resp = post("/procurement/purchase-orders/" + created.id() + "/issue", null, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void cancelDraftPO_returns200() {
        var created = post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(selectedPrId, null, null), PODetailDto.class).getBody();

        var resp = post("/procurement/purchase-orders/" + created.id() + "/cancel",
                new CancelPORequest("Not needed"), PODetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("cancelled");
    }

    @Test
    void cancelIssuedPO_returns200() {
        var created = post("/procurement/purchase-orders/from-quotation",
                new FromQuotationPORequest(selectedPrId, null, null), PODetailDto.class).getBody();
        post("/procurement/purchase-orders/" + created.id() + "/issue", null, PODetailDto.class);

        var resp = post("/procurement/purchase-orders/" + created.id() + "/cancel",
                new CancelPORequest("Supplier cancelled"), PODetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("cancelled");
    }

    @Test
    void accessWithoutToken_returns403() {
        assertThat(restTemplate.getForEntity("/procurement/purchase-orders", String.class)
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
