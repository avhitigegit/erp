package com.erp.inventory.web;

import com.erp.inventory.api.ItemDto;
import com.erp.inventory.web.dto.*;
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
class GrnControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;
    private UUID itemId;
    private UUID supplierId;
    private UUID storeId;

    @BeforeEach
    void setup() {
        var loginResp = restTemplate.postForEntity(
                "/auth/login", new LoginRequest("admin", "Admin@1234"), LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = loginResp.getBody().accessToken();

        // Give admin Procurement Manager role for approvals
        post("/platform/users/00000000-0000-0000-0000-000000000100/roles",
                new AssignRolesRequest(List.of(
                        UUID.fromString("00000000-0000-0000-0000-000000000010"),
                        UUID.fromString("00000000-0000-0000-0000-000000000011"))),
                String.class);

        String uid = UUID.randomUUID().toString().substring(0, 6);

        itemId = post("/inventory/items",
                new CreateItemRequest("GRN-ITM-" + uid, "GRN Test Item " + uid, null, "pcs", null),
                ItemDto.class).getBody().id();

        supplierId = post("/procurement/suppliers",
                new CreateSupplierRequest("GRN-SUP-" + uid, "GRN Supplier " + uid,
                        "Contact", "+94711234567", uid + "@test.lk",
                        "Addr", "cash", null, null, null),
                SupplierDto.class).getBody().id();

        storeId = post("/inventory/stores",
                new CreateStoreRequest("STR-" + uid, "Main Warehouse " + uid,
                        "head_office", null, "Colombo"),
                StoreDto.class).getBody().id();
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

    private CreateGrnRequest grnRequest() {
        return new CreateGrnRequest(null, supplierId, storeId,
                LocalDate.now(), "cash", "Test GRN",
                List.of(new GrnLineRequest(null, itemId,
                        new BigDecimal("10"), new BigDecimal("500.00"), null)));
    }

    // ── store tests ────────────────────────────────────────────────────────────

    @Test
    void createStore_returns201WithCorrectData() {
        String uid = UUID.randomUUID().toString().substring(0, 6);
        var resp = post("/inventory/stores",
                new CreateStoreRequest("NEW-" + uid, "New Store " + uid, "site", null, null),
                StoreDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().code()).isEqualTo("NEW-" + uid);
        assertThat(resp.getBody().type()).isEqualTo("site");
        assertThat(resp.getBody().status()).isEqualTo("active");
    }

    @Test
    void listStores_returnsCreatedStore() {
        var resp = restTemplate.exchange(
                "/inventory/stores", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<StoreDto>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotEmpty();
    }

    @Test
    void createStore_duplicateCode_returns409() {
        String uid = UUID.randomUUID().toString().substring(0, 6);
        post("/inventory/stores",
                new CreateStoreRequest("DUP-" + uid, "Store " + uid, "site", null, null),
                StoreDto.class);

        var resp = post("/inventory/stores",
                new CreateStoreRequest("DUP-" + uid, "Store2 " + uid, "site", null, null),
                String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    // ── GRN lifecycle tests ────────────────────────────────────────────────────

    @Test
    void createGRN_returns201WithDraftStatus() {
        var resp = post("/inventory/grns", grnRequest(), GrnDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        GrnDetailDto body = resp.getBody();
        assertThat(body.grnNumber()).isNotBlank();
        assertThat(body.status()).isEqualTo("draft");
        assertThat(body.lines()).hasSize(1);
        assertThat(body.lines().get(0).qtyReceived()).isEqualByComparingTo(new BigDecimal("10"));
    }

    @Test
    void getGRN_byId_returns200() {
        var created = post("/inventory/grns", grnRequest(), GrnDetailDto.class).getBody();

        var resp = get("/inventory/grns/" + created.id(), GrnDetailDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().id()).isEqualTo(created.id());
    }

    @Test
    void getGRN_unknownId_returns404() {
        assertThat(get("/inventory/grns/" + UUID.randomUUID(), String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void confirmGRN_postsStockAndChangesStatus() {
        var created = post("/inventory/grns", grnRequest(), GrnDetailDto.class).getBody();

        var resp = post("/inventory/grns/" + created.id() + "/confirm", null, GrnDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("confirmed");

        // Verify stock balance was updated
        var balance = get(
                "/inventory/stock/balance?storeId=" + storeId + "&itemId=" + itemId,
                StockBalanceDto[].class).getBody();
        assertThat(balance).isNotEmpty();
        assertThat(balance[0].qtyOnHand()).isEqualByComparingTo(new BigDecimal("10"));
        assertThat(balance[0].avgCost()).isEqualByComparingTo(new BigDecimal("500.00"));
    }

    @Test
    void confirmGRN_alreadyConfirmed_returns400() {
        var created = post("/inventory/grns", grnRequest(), GrnDetailDto.class).getBody();
        post("/inventory/grns/" + created.id() + "/confirm", null, GrnDetailDto.class);

        var resp = post("/inventory/grns/" + created.id() + "/confirm", null, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void voidGRN_confirmedGRN_reversesStock() {
        var created = post("/inventory/grns", grnRequest(), GrnDetailDto.class).getBody();
        post("/inventory/grns/" + created.id() + "/confirm", null, GrnDetailDto.class);

        var resp = post("/inventory/grns/" + created.id() + "/void",
                new VoidGrnRequest("Incorrect delivery"), GrnDetailDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().status()).isEqualTo("voided");

        // Balance should be back to zero
        var balance = get(
                "/inventory/stock/balance?storeId=" + storeId + "&itemId=" + itemId,
                StockBalanceDto[].class).getBody();
        assertThat(balance[0].qtyOnHand()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void voidDraftGRN_returns400() {
        var created = post("/inventory/grns", grnRequest(), GrnDetailDto.class).getBody();

        var resp = post("/inventory/grns/" + created.id() + "/void",
                new VoidGrnRequest("Mistake"), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void listGRNs_returnsPage() {
        post("/inventory/grns", grnRequest(), GrnDetailDto.class);

        var resp = restTemplate.exchange(
                "/inventory/grns", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("content");
    }

    @Test
    void stockLedger_afterConfirm_hasOneEntry() {
        var created = post("/inventory/grns", grnRequest(), GrnDetailDto.class).getBody();
        post("/inventory/grns/" + created.id() + "/confirm", null, GrnDetailDto.class);

        var resp = get(
                "/inventory/stock/ledger?itemId=" + itemId + "&storeId=" + storeId,
                StockLedgerDto[].class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).hasSize(1);
        assertThat(resp.getBody()[0].docType()).isEqualTo("GRN");
        assertThat(resp.getBody()[0].qtyIn()).isEqualByComparingTo(new BigDecimal("10"));
        assertThat(resp.getBody()[0].runningBalance()).isEqualByComparingTo(new BigDecimal("10"));
    }

    @Test
    void accessWithoutToken_returns403() {
        assertThat(restTemplate.getForEntity("/inventory/grns", String.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }
}
