package com.erp.platform.web;

import com.erp.platform.web.dto.*;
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

/**
 * Integration tests for UserController and RoleController.
 * Uses Testcontainers PostgreSQL so Flyway runs against a real database
 * (including seed data). TestRestTemplate automatically prepends
 * server.servlet.context-path (/api), so paths here omit that prefix.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class UserControllerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private static final UUID ADMIN_ID          = UUID.fromString("00000000-0000-0000-0000-000000000100");
    private static final UUID SYSTEM_ADMIN_ROLE = UUID.fromString("00000000-0000-0000-0000-000000000010");

    private String adminToken;

    @BeforeEach
    void obtainToken() {
        // TestRestTemplate prepends context-path (/api), so paths start from /auth, /platform, etc.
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

    // ── tests ──────────────────────────────────────────────────────────────────

    @Test
    void listUsers_asAdmin_returns200ContainingAdminUser() {
        var resp = get("/platform/users", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("admin");
    }

    @Test
    void createUser_asAdmin_returns201WithCorrectData() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        var req = new CreateUserRequest("user_" + unique, unique + "@erp.local", "Password@1234", List.of(SYSTEM_ADMIN_ROLE));

        var resp = post("/platform/users", req, UserResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().username()).isEqualTo(req.username());
        assertThat(resp.getBody().email()).isEqualTo(req.email());
        assertThat(resp.getBody().status()).isEqualTo("active");
        assertThat(resp.getBody().roles()).contains("System Admin");
    }

    @Test
    void createUser_duplicateUsername_returns409() {
        var req = new CreateUserRequest("admin", "dup@erp.local", "Password@1234", List.of());
        var resp = post("/platform/users", req, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void getUser_byAdminId_returns200WithRoles() {
        var resp = get("/platform/users/" + ADMIN_ID, UserResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().username()).isEqualTo("admin");
        assertThat(resp.getBody().roles()).contains("System Admin");
    }

    @Test
    void getUser_unknownId_returns404() {
        var resp = get("/platform/users/" + UUID.randomUUID(), String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void updateUser_email_returns200WithUpdatedEmail() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        var created = post("/platform/users",
                new CreateUserRequest("upd_" + unique, unique + "@erp.local", "Password@1234", List.of()),
                UserResponse.class);
        UUID id = created.getBody().id();

        var resp = put("/platform/users/" + id,
                new UpdateUserRequest("new_" + unique + "@erp.local", null),
                UserResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().email()).isEqualTo("new_" + unique + "@erp.local");
    }

    @Test
    void deactivateUser_returns204_thenGetReturns404() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        var created = post("/platform/users",
                new CreateUserRequest("del_" + unique, unique + "@erp.local", "Password@1234", List.of()),
                UserResponse.class);
        UUID id = created.getBody().id();

        assertThat(delete("/platform/users/" + id).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(get("/platform/users/" + id, String.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void assignRoles_returns204_thenRoleAppearsOnUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        var created = post("/platform/users",
                new CreateUserRequest("role_" + unique, unique + "@erp.local", "Password@1234", List.of()),
                UserResponse.class);
        UUID id = created.getBody().id();

        var assignResp = post("/platform/users/" + id + "/roles",
                new AssignRolesRequest(List.of(SYSTEM_ADMIN_ROLE)),
                Void.class);
        assertThat(assignResp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        var user = get("/platform/users/" + id, UserResponse.class);
        assertThat(user.getBody().roles()).contains("System Admin");
    }

    @Test
    void listRoles_asAdmin_returns200() {
        var resp = get("/platform/roles", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).contains("System Admin");
    }

    @Test
    void listPermissions_asAdmin_returnsGroupedByModule() {
        var resp = restTemplate.exchange(
                "/platform/roles/permissions",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<Map<String, List<PermissionResponse>>>() {});
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).containsKey("platform");
        assertThat(resp.getBody()).containsKey("procurement");
    }

    @Test
    void accessWithoutToken_returns403() {
        // No Authorization header → Spring Security rejects with 403
        var resp = restTemplate.getForEntity("/platform/users", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
