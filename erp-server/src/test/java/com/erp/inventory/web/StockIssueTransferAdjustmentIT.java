package com.erp.inventory.web;

import com.erp.inventory.api.ItemDto;
import com.erp.inventory.web.dto.*;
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
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class StockIssueTransferAdjustmentIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;
    private UUID itemId;
    private UUID fromStoreId;
    private UUID toStoreId;

    @BeforeEach
    void setup() {
        var loginResp = restTemplate.postForEntity(
                "/auth/login", new LoginRequest("admin", "Admin@1234"), LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = loginResp.getBody().accessToken();

        post("/platform/users/00000000-0000-0000-0000-000000000100/roles",
                new AssignRolesRequest(List.of(
                        UUID.fromString("00000000-0000-0000-0000-000000000010"),
                        UUID.fromString("00000000-0000-0000-0000-000000000011"))),
                String.class);

        String uid = UUID.randomUUID().toString().substring(0, 6);

        itemId = post("/inventory/items",
                new CreateItemRequest("IST-ITM-" + uid, "Issue Test Item " + uid, null, "pcs", null),
                ItemDto.class).getBody().id();

        fromStoreId = post("/inventory/stores",
                new CreateStoreRequest("FROM-" + uid, "From Store " + uid, "head_office", null, "Colombo"),
                StoreDto.class).getBody().id();

        toStoreId = post("/inventory/stores",
                new CreateStoreRequest("TO-" + uid, "To Store " + uid, "site", null, "Kandy"),
                StoreDto.class).getBody().id();

        // Add stock to fromStore: receive 20 units via GRN
        var grn = post("/inventory/grns",
                new CreateGrnRequest(null, UUID.randomUUID(), fromStoreId,
                        LocalDate.now(), "cash", "Initial stock",
                        List.of(new GrnLineRequest(null, itemId,
                                new BigDecimal("20"), new BigDecimal("500.00"), null))),
                GrnDetailDto.class).getBody();
        post("/inventory/grns/" + grn.id() + "/confirm", null, GrnDetailDto.class);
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

    private StockBalanceDto balanceFor(UUID storeId, UUID itemId) {
        StockBalanceDto[] balances = get(
                "/inventory/stock/balance?storeId=" + storeId + "&itemId=" + itemId,
                StockBalanceDto[].class).getBody();
        if (balances == null || balances.length == 0)
            return new StockBalanceDto(itemId, storeId, BigDecimal.ZERO, BigDecimal.ZERO, null);
        return balances[0];
    }

    record ApprovalBody(String comment) {}

    // ── Issue Note tests ───────────────────────────────────────────────────────

    @Test
    void createIssueNote_returnsDraftStatus() {
        var resp = post("/inventory/issue-notes",
                new CreateIssueNoteRequest(
                        fromStoreId, "employee", null, "John Doe",
                        "Site maintenance", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("5"), new BigDecimal("500.00")))),
                IssueNoteDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        IssueNoteDetailDto body = resp.getBody();
        assertThat(body.issueNumber()).isNotBlank();
        assertThat(body.status()).isEqualTo("draft");
        assertThat(body.lines()).hasSize(1);
        assertThat(body.lines().get(0).quantity()).isEqualByComparingTo(new BigDecimal("5"));
    }

    @Test
    void getIssueNote_byId_returns200() {
        var created = post("/inventory/issue-notes",
                new CreateIssueNoteRequest(fromStoreId, "other", null, "Project X",
                        "Purpose", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("2"),
                                new BigDecimal("500.00")))),
                IssueNoteDetailDto.class).getBody();

        var resp = get("/inventory/issue-notes/" + created.id(), IssueNoteDetailDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().id()).isEqualTo(created.id());
    }

    @Test
    void getIssueNote_unknownId_returns404() {
        assertThat(get("/inventory/issue-notes/" + UUID.randomUUID(), String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void confirmIssue_decreasesStockBalance() {
        var created = post("/inventory/issue-notes",
                new CreateIssueNoteRequest(fromStoreId, "employee", null, "Alice",
                        "Daily usage", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("6"),
                                new BigDecimal("500.00")))),
                IssueNoteDetailDto.class).getBody();

        var resp = post("/inventory/issue-notes/" + created.id() + "/confirm",
                null, IssueNoteDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("issued");

        // Stock should have decreased by 6 (20 - 6 = 14)
        assertThat(balanceFor(fromStoreId, itemId).qtyOnHand())
                .isEqualByComparingTo(new BigDecimal("14"));
    }

    @Test
    void confirmIssue_insufficientStock_returns400() {
        var created = post("/inventory/issue-notes",
                new CreateIssueNoteRequest(fromStoreId, "vehicle", null, "Truck-01",
                        "Fuel usage", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("999"),
                                new BigDecimal("500.00")))),
                IssueNoteDetailDto.class).getBody();

        var resp = post("/inventory/issue-notes/" + created.id() + "/confirm", null, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void confirmIssue_alreadyIssued_returns400() {
        var created = post("/inventory/issue-notes",
                new CreateIssueNoteRequest(fromStoreId, "employee", null, "Bob",
                        "Tool issue", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("1"),
                                new BigDecimal("500.00")))),
                IssueNoteDetailDto.class).getBody();
        post("/inventory/issue-notes/" + created.id() + "/confirm", null, IssueNoteDetailDto.class);

        var resp = post("/inventory/issue-notes/" + created.id() + "/confirm", null, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void voidIssueNote_reversesStock() {
        var created = post("/inventory/issue-notes",
                new CreateIssueNoteRequest(fromStoreId, "employee", null, "Charlie",
                        "Equipment", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("4"),
                                new BigDecimal("500.00")))),
                IssueNoteDetailDto.class).getBody();
        post("/inventory/issue-notes/" + created.id() + "/confirm", null, IssueNoteDetailDto.class);

        BigDecimal beforeVoid = balanceFor(fromStoreId, itemId).qtyOnHand();

        var resp = post("/inventory/issue-notes/" + created.id() + "/void",
                new VoidIssueNoteRequest("Returned to store"), IssueNoteDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("voided");
        assertThat(balanceFor(fromStoreId, itemId).qtyOnHand())
                .isEqualByComparingTo(beforeVoid.add(new BigDecimal("4")));
    }

    @Test
    void voidDraftIssueNote_returns400() {
        var created = post("/inventory/issue-notes",
                new CreateIssueNoteRequest(fromStoreId, "other", null, "Test",
                        "Purpose", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("1"),
                                new BigDecimal("500.00")))),
                IssueNoteDetailDto.class).getBody();

        var resp = post("/inventory/issue-notes/" + created.id() + "/void",
                new VoidIssueNoteRequest("Mistake"), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void listIssueNotes_returnsPage() {
        post("/inventory/issue-notes",
                new CreateIssueNoteRequest(fromStoreId, "other", null, "General",
                        "Purpose", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("1"),
                                new BigDecimal("500.00")))),
                IssueNoteDetailDto.class);

        var resp = restTemplate.exchange(
                "/inventory/issue-notes", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("content");
    }

    // ── Stock Transfer tests ───────────────────────────────────────────────────

    @Test
    void createTransfer_returnsDraftStatus() {
        var resp = post("/inventory/stock-transfers",
                new CreateTransferRequest(fromStoreId, toStoreId, LocalDate.now(), "Rebalancing",
                        List.of(new TransferLineRequest(itemId, new BigDecimal("5"),
                                new BigDecimal("500.00")))),
                TransferDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().status()).isEqualTo("draft");
        assertThat(resp.getBody().transferNumber()).isNotBlank();
    }

    @Test
    void completeTransfer_movesStockBetweenStores() {
        var transfer = post("/inventory/stock-transfers",
                new CreateTransferRequest(fromStoreId, toStoreId, LocalDate.now(), null,
                        List.of(new TransferLineRequest(itemId, new BigDecimal("8"),
                                new BigDecimal("500.00")))),
                TransferDetailDto.class).getBody();

        var resp = post("/inventory/stock-transfers/" + transfer.id() + "/complete",
                null, TransferDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("completed");

        // Source decremented by 8 (20 - 8 = 12)
        assertThat(balanceFor(fromStoreId, itemId).qtyOnHand())
                .isEqualByComparingTo(new BigDecimal("12"));
        // Destination received 8
        assertThat(balanceFor(toStoreId, itemId).qtyOnHand())
                .isEqualByComparingTo(new BigDecimal("8"));
    }

    @Test
    void completeTransfer_sameStore_returns409() {
        var resp = post("/inventory/stock-transfers",
                new CreateTransferRequest(fromStoreId, fromStoreId, LocalDate.now(), null,
                        List.of(new TransferLineRequest(itemId, new BigDecimal("1"),
                                new BigDecimal("500.00")))),
                String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void completeTransfer_insufficientStock_returns400() {
        var transfer = post("/inventory/stock-transfers",
                new CreateTransferRequest(fromStoreId, toStoreId, LocalDate.now(), null,
                        List.of(new TransferLineRequest(itemId, new BigDecimal("999"),
                                new BigDecimal("500.00")))),
                TransferDetailDto.class).getBody();

        var resp = post("/inventory/stock-transfers/" + transfer.id() + "/complete",
                null, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void getTransfer_unknownId_returns404() {
        assertThat(get("/inventory/stock-transfers/" + UUID.randomUUID(), String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    // ── Stock Adjustment tests ─────────────────────────────────────────────────

    @Test
    void createAdjustment_returnsPendingApproval() {
        var resp = post("/inventory/stock-adjustments",
                new CreateAdjustmentRequest(fromStoreId, LocalDate.now(),
                        "count_correction", "Cycle count adjustment",
                        List.of(new AdjustmentLineRequest(itemId, new BigDecimal("3"),
                                new BigDecimal("500.00")))),
                AdjustmentDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        AdjustmentDetailDto body = resp.getBody();
        assertThat(body.status()).isEqualTo("pending_approval");
        assertThat(body.adjustmentNumber()).isNotBlank();
        assertThat(body.approvalInstanceId()).isNotNull();
    }

    @Test
    void approveAdjustment_updatesStock() {
        var adjustment = post("/inventory/stock-adjustments",
                new CreateAdjustmentRequest(fromStoreId, LocalDate.now(),
                        "damage", "Damaged goods",
                        List.of(new AdjustmentLineRequest(itemId, new BigDecimal("-2"),
                                new BigDecimal("500.00")))),
                AdjustmentDetailDto.class).getBody();

        BigDecimal beforeAdj = balanceFor(fromStoreId, itemId).qtyOnHand();

        // Admin approves via approval endpoint
        post("/approvals/" + adjustment.approvalInstanceId() + "/approve",
                new ApprovalBody("Approved for testing"), String.class);

        // Verify status changed to approved
        var updated = get("/inventory/stock-adjustments/" + adjustment.id(),
                AdjustmentDetailDto.class).getBody();
        assertThat(updated.status()).isEqualTo("approved");

        // Stock should have decreased by 2
        assertThat(balanceFor(fromStoreId, itemId).qtyOnHand())
                .isEqualByComparingTo(beforeAdj.subtract(new BigDecimal("2")));
    }

    @Test
    void getAdjustment_unknownId_returns404() {
        assertThat(get("/inventory/stock-adjustments/" + UUID.randomUUID(), String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void listAdjustments_returnsPage() {
        post("/inventory/stock-adjustments",
                new CreateAdjustmentRequest(fromStoreId, LocalDate.now(),
                        "other", null,
                        List.of(new AdjustmentLineRequest(itemId, new BigDecimal("1"),
                                new BigDecimal("500.00")))),
                AdjustmentDetailDto.class);

        var resp = restTemplate.exchange(
                "/inventory/stock-adjustments", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("content");
    }

    @Test
    void voidPendingAdjustment_changesStatusToVoided() {
        var adjustment = post("/inventory/stock-adjustments",
                new CreateAdjustmentRequest(fromStoreId, LocalDate.now(),
                        "loss", "Theft",
                        List.of(new AdjustmentLineRequest(itemId, new BigDecimal("-1"),
                                new BigDecimal("500.00")))),
                AdjustmentDetailDto.class).getBody();

        var resp = post("/inventory/stock-adjustments/" + adjustment.id() + "/void",
                new VoidAdjustmentRequest("Created in error"), AdjustmentDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("voided");
    }

    @Test
    void accessWithoutToken_returns403() {
        assertThat(restTemplate.getForEntity("/inventory/issue-notes", String.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }
}
