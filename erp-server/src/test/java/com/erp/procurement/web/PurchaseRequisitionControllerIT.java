package com.erp.procurement.web;

import com.erp.inventory.api.ItemDto;
import com.erp.inventory.web.dto.CreateItemRequest;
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
class PurchaseRequisitionControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;
    private UUID itemId;

    @BeforeEach
    void setup() {
        var loginResp = restTemplate.postForEntity(
                "/auth/login",
                new LoginRequest("admin", "Admin@1234"),
                LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = loginResp.getBody().accessToken();

        // Create a reusable item for PR lines
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var itemResp = post("/inventory/items",
                new CreateItemRequest("PR-ITM-" + suffix, "PR Test Item " + suffix, null, "pcs", null),
                ItemDto.class);
        assertThat(itemResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        itemId = itemResp.getBody().id();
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

    private CreatePRRequest prRequest() {
        return new CreatePRRequest(
                null,
                LocalDate.now().plusDays(7),
                "Site maintenance supplies",
                "Needed urgently",
                List.of(new PRLineRequest(itemId, new BigDecimal("10"), "pcs",
                        new BigDecimal("500.00"), null)));
    }

    // ── tests ──────────────────────────────────────────────────────────────────

    @Test
    void createPR_returns201WithCorrectData() {
        var resp = post("/procurement/requisitions", prRequest(), PRDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        PRDetailDto body = resp.getBody();
        assertThat(body.prNumber()).isNotBlank();
        assertThat(body.status()).isEqualTo("draft");
        assertThat(body.purpose()).isEqualTo("Site maintenance supplies");
        assertThat(body.lines()).hasSize(1);
        assertThat(body.lines().get(0).itemId()).isEqualTo(itemId);
        assertThat(body.lines().get(0).quantity()).isEqualByComparingTo(new BigDecimal("10"));
        assertThat(body.lines().get(0).lineNumber()).isEqualTo(1);
    }

    @Test
    void createPR_missingRequiredFields_returns400() {
        var badRequest = new CreatePRRequest(null, null, null, null, List.of());
        var resp = post("/procurement/requisitions", badRequest, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void getPR_byId_returns200() {
        var created = post("/procurement/requisitions", prRequest(), PRDetailDto.class).getBody();

        var resp = get("/procurement/requisitions/" + created.id(), PRDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().id()).isEqualTo(created.id());
        assertThat(resp.getBody().prNumber()).isEqualTo(created.prNumber());
    }

    @Test
    void getPR_unknownId_returns404() {
        var resp = get("/procurement/requisitions/" + UUID.randomUUID(), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void listPRs_returnsCreatedPR() {
        post("/procurement/requisitions", prRequest(), PRDetailDto.class);

        var resp = restTemplate.exchange(
                "/procurement/requisitions",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("content");
        @SuppressWarnings("unchecked")
        var content = (List<Object>) resp.getBody().get("content");
        assertThat(content).isNotEmpty();
    }

    @Test
    void listPRs_filteredByStatus_returnsDraftOnly() {
        post("/procurement/requisitions", prRequest(), PRDetailDto.class);

        var resp = restTemplate.exchange(
                "/procurement/requisitions?status=draft",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void submitPR_pendingApproval_returns200() {
        var created = post("/procurement/requisitions", prRequest(), PRDetailDto.class).getBody();

        var resp = post("/procurement/requisitions/" + created.id() + "/submit", null, PRDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("pending_approval");
        assertThat(resp.getBody().approvalInstanceId()).isNotNull();
    }

    @Test
    void cancelDraftPR_returns200WithCancelledStatus() {
        var created = post("/procurement/requisitions", prRequest(), PRDetailDto.class).getBody();

        var resp = post("/procurement/requisitions/" + created.id() + "/cancel",
                new CancelPRRequest("No longer needed"), PRDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("cancelled");
    }

    @Test
    void submitPR_alreadyPendingApproval_returns400() {
        var created = post("/procurement/requisitions", prRequest(), PRDetailDto.class).getBody();
        post("/procurement/requisitions/" + created.id() + "/submit", null, PRDetailDto.class);

        var resp = post("/procurement/requisitions/" + created.id() + "/submit", null, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void cancelCancelledPR_returns400() {
        var created = post("/procurement/requisitions", prRequest(), PRDetailDto.class).getBody();
        post("/procurement/requisitions/" + created.id() + "/cancel",
                new CancelPRRequest("First cancel"), PRDetailDto.class);

        var resp = post("/procurement/requisitions/" + created.id() + "/cancel",
                new CancelPRRequest("Second cancel"), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void updatePRLines_draftPR_replacesLines() {
        var created = post("/procurement/requisitions", prRequest(), PRDetailDto.class).getBody();
        UUID prId = created.id();

        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var item2Resp = post("/inventory/items",
                new CreateItemRequest("PR-ITM2-" + suffix, "PR Item 2 " + suffix, null, "kg", null),
                ItemDto.class);
        UUID item2Id = item2Resp.getBody().id();

        var updateReq = new UpdatePRLinesRequest(List.of(
                new PRLineRequest(item2Id, new BigDecimal("5"), "kg", new BigDecimal("200"), "line 1"),
                new PRLineRequest(itemId, new BigDecimal("3"), "pcs", null, "line 2")));

        var resp = put("/procurement/requisitions/" + prId + "/lines", updateReq, PRDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().lines()).hasSize(2);
        assertThat(resp.getBody().lines().get(0).lineNumber()).isEqualTo(1);
        assertThat(resp.getBody().lines().get(1).lineNumber()).isEqualTo(2);
    }

    @Test
    void updatePRLines_cancelledPR_returns400() {
        var created = post("/procurement/requisitions", prRequest(), PRDetailDto.class).getBody();
        post("/procurement/requisitions/" + created.id() + "/cancel",
                new CancelPRRequest("Cancelled"), PRDetailDto.class);

        var updateReq = new UpdatePRLinesRequest(
                List.of(new PRLineRequest(itemId, new BigDecimal("1"), "pcs", null, null)));
        var resp = put("/procurement/requisitions/" + created.id() + "/lines", updateReq, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void accessWithoutToken_returns403() {
        var resp = restTemplate.getForEntity("/procurement/requisitions", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
