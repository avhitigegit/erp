package com.erp.procurement.web;

import com.erp.platform.web.dto.LoginRequest;
import com.erp.platform.web.dto.LoginResponse;
import com.erp.procurement.web.dto.CreateSupplierRequest;
import com.erp.procurement.web.dto.SupplierDto;
import com.erp.procurement.web.dto.SupplierListItemDto;
import com.erp.procurement.web.dto.UpdateSupplierRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class SupplierControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;

    @BeforeEach
    void obtainToken() {
        var resp = restTemplate.postForEntity(
                "/auth/login",
                new LoginRequest("admin", "Admin@1234"),
                LoginResponse.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = resp.getBody().accessToken();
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

    private CreateSupplierRequest supplierRequest(String suffix) {
        return new CreateSupplierRequest(
                "SUP-" + suffix, "Test Supplier " + suffix,
                "Contact " + suffix, "+94711234567",
                suffix + "@supplier.lk", "123 Main St",
                "cash", null, null, null);
    }

    // ── tests ──────────────────────────────────────────────────────────────────

    @Test
    void createSupplier_returns201WithCorrectData() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var resp = post("/procurement/suppliers", supplierRequest(suffix), SupplierDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        SupplierDto body = resp.getBody();
        assertThat(body.code()).isEqualTo("SUP-" + suffix);
        assertThat(body.name()).isEqualTo("Test Supplier " + suffix);
        assertThat(body.paymentTerms()).isEqualTo("cash");
        assertThat(body.status()).isEqualTo("active");
        assertThat(body.outstandingBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void createSupplier_duplicateCode_returns409() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        post("/procurement/suppliers", supplierRequest(suffix), SupplierDto.class);

        var resp = post("/procurement/suppliers", supplierRequest(suffix), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void listSuppliers_returnsCreatedSupplier() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        post("/procurement/suppliers", supplierRequest(suffix), SupplierDto.class);

        var resp = restTemplate.exchange(
                "/procurement/suppliers",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("content");
    }

    @Test
    void listSuppliers_searchByName_filtersResults() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        post("/procurement/suppliers", supplierRequest(suffix), SupplierDto.class);

        var resp = restTemplate.exchange(
                "/procurement/suppliers?search=Test+Supplier+" + suffix,
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void getSupplier_byId_returns200() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/procurement/suppliers", supplierRequest(suffix), SupplierDto.class);
        UUID id = created.getBody().id();

        var resp = get("/procurement/suppliers/" + id, SupplierDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().id()).isEqualTo(id);
    }

    @Test
    void getSupplier_unknownId_returns404() {
        var resp = get("/procurement/suppliers/" + UUID.randomUUID(), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void updateSupplier_changesName_returns200() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/procurement/suppliers", supplierRequest(suffix), SupplierDto.class);
        UUID id = created.getBody().id();

        var update = new UpdateSupplierRequest("Updated Name " + suffix, null, null,
                null, null, "credit", new BigDecimal("500000"), 45, null, null);
        var resp = put("/procurement/suppliers/" + id, update, SupplierDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().name()).isEqualTo("Updated Name " + suffix);
        assertThat(resp.getBody().paymentTerms()).isEqualTo("credit");
        assertThat(resp.getBody().creditDays()).isEqualTo(45);
    }

    @Test
    void deactivateSupplier_returns204_thenNotFoundOnGet() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/procurement/suppliers", supplierRequest(suffix), SupplierDto.class);
        UUID id = created.getBody().id();

        assertThat(delete("/procurement/suppliers/" + id).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(get("/procurement/suppliers/" + id, String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void purchaseHistory_returnsEmptyList() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/procurement/suppliers", supplierRequest(suffix), SupplierDto.class);
        UUID id = created.getBody().id();

        var resp = get("/procurement/suppliers/" + id + "/purchase-history", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isEqualTo("[]");
    }

    @Test
    void accessWithoutToken_returns403() {
        var resp = restTemplate.getForEntity("/procurement/suppliers", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
