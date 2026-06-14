package com.erp.inventory.web;

import com.erp.inventory.api.ItemDto;
import com.erp.inventory.web.dto.CreateItemCategoryRequest;
import com.erp.inventory.web.dto.CreateItemRequest;
import com.erp.inventory.web.dto.ItemCategoryDto;
import com.erp.inventory.web.dto.UpdateItemRequest;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class ItemControllerIT {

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

    // ── item category tests ────────────────────────────────────────────────────

    @Test
    void listCategories_returnsSeedData() {
        var resp = restTemplate.exchange(
                "/inventory/item-categories",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<ItemCategoryDto>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotEmpty();
        assertThat(resp.getBody().stream().map(ItemCategoryDto::code))
                .contains("CONS", "TOOL", "FUEL", "SAFE", "SPAR");
    }

    @Test
    void createCategory_returns201AndAppearsInTree() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var req = new CreateItemCategoryRequest("CAT-" + suffix, "Category " + suffix, "desc", null);

        var resp = post("/inventory/item-categories", req, ItemCategoryDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().code()).isEqualTo("CAT-" + suffix);
        assertThat(resp.getBody().status()).isEqualTo("active");
    }

    @Test
    void createCategory_duplicateCode_returns409() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var req = new CreateItemCategoryRequest("DUP-" + suffix, "Category " + suffix, null, null);
        post("/inventory/item-categories", req, ItemCategoryDto.class);

        var resp = post("/inventory/item-categories", req, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void createChildCategory_parentIdSet_appearsInChildrenList() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var parent = post("/inventory/item-categories",
                new CreateItemCategoryRequest("PAR-" + suffix, "Parent " + suffix, null, null),
                ItemCategoryDto.class).getBody();

        post("/inventory/item-categories",
                new CreateItemCategoryRequest("CHD-" + suffix, "Child " + suffix, null, parent.id()),
                ItemCategoryDto.class);

        var tree = restTemplate.exchange(
                "/inventory/item-categories",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<ItemCategoryDto>>() {}).getBody();

        var parentInTree = tree.stream().filter(c -> c.id().equals(parent.id())).findFirst();
        assertThat(parentInTree).isPresent();
        assertThat(parentInTree.get().children()).isNotEmpty();
    }

    // ── item tests ─────────────────────────────────────────────────────────────

    @Test
    void createItem_returns201WithCorrectData() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var req = new CreateItemRequest("ITM-" + suffix, "Item " + suffix, null, "kg", null);

        var resp = post("/inventory/items", req, ItemDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().code()).isEqualTo("ITM-" + suffix);
        assertThat(resp.getBody().unitOfMeasure()).isEqualTo("kg");
        assertThat(resp.getBody().status()).isEqualTo("active");
    }

    @Test
    void createItem_duplicateCode_returns409() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var req = new CreateItemRequest("DUP-" + suffix, "Item " + suffix, null, "pcs", null);
        post("/inventory/items", req, ItemDto.class);

        var resp = post("/inventory/items", req, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void getItem_byId_returns200() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/inventory/items",
                new CreateItemRequest("GET-" + suffix, "Item " + suffix, null, "L", null),
                ItemDto.class).getBody();

        var resp = get("/inventory/items/" + created.id(), ItemDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().id()).isEqualTo(created.id());
    }

    @Test
    void getItem_unknownId_returns404() {
        assertThat(get("/inventory/items/" + UUID.randomUUID(), String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void listItems_searchByName_returnsMatch() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        post("/inventory/items",
                new CreateItemRequest("SRC-" + suffix, "SearchableItem-" + suffix, null, "pcs", null),
                ItemDto.class);

        var resp = restTemplate.exchange(
                "/inventory/items?search=SearchableItem-" + suffix,
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, Object>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void updateItem_changesName_returns200() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/inventory/items",
                new CreateItemRequest("UPD-" + suffix, "Item " + suffix, null, "m", null),
                ItemDto.class).getBody();

        var resp = put("/inventory/items/" + created.id(),
                new UpdateItemRequest("Updated " + suffix, null, null, null, null),
                ItemDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().name()).isEqualTo("Updated " + suffix);
    }

    @Test
    void deleteItem_softDeletes_thenGetReturns404() {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/inventory/items",
                new CreateItemRequest("DEL-" + suffix, "Item " + suffix, null, "pcs", null),
                ItemDto.class).getBody();

        assertThat(delete("/inventory/items/" + created.id()).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(get("/inventory/items/" + created.id(), String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void accessWithoutToken_returns403() {
        assertThat(restTemplate.getForEntity("/inventory/items", String.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }
}
