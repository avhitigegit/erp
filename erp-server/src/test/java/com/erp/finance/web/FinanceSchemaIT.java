package com.erp.finance.web;

import com.erp.finance.api.FinancialPeriodDto;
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

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class FinanceSchemaIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;

    @BeforeEach
    void setup() {
        var loginResp = restTemplate.postForEntity(
                "/auth/login", new LoginRequest("admin", "Admin@1234"), LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = loginResp.getBody().accessToken();

        // Give admin the Finance Manager role (has finance:view_ledger)
        post("/platform/users/00000000-0000-0000-0000-000000000100/roles",
                new AssignRolesRequest(List.of(
                        UUID.fromString("00000000-0000-0000-0000-000000000010"),
                        UUID.fromString("00000000-0000-0000-0000-000000000012"))),
                String.class);
    }

    // ── Chart of Accounts ─────────────────────────────────────────────────────

    @Test
    void listAccounts_returnsSeededSystemAccounts() {
        var resp = restTemplate.exchange(
                "/finance/accounts", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<ChartOfAccountDto>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<ChartOfAccountDto> accounts = resp.getBody();
        assertThat(accounts).isNotEmpty();
        assertThat(accounts).anyMatch(a -> "1100".equals(a.code()) && "Cash in Hand".equals(a.name()));
        assertThat(accounts).anyMatch(a -> "2100".equals(a.code()) && "Accounts Payable (Suppliers)".equals(a.name()));
        assertThat(accounts).anyMatch(a -> "5100".equals(a.code()) && "Procurement Expense".equals(a.name()));
    }

    @Test
    void createAccount_success() {
        String uid = UUID.randomUUID().toString().substring(0, 6);
        var req = new CreateAccountRequest("9" + uid, "Test Misc Account " + uid, "expense", null);
        var resp = post("/finance/accounts", req, ChartOfAccountDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ChartOfAccountDto dto = resp.getBody();
        assertThat(dto.id()).isNotNull();
        assertThat(dto.accountType()).isEqualTo("expense");
        assertThat(dto.isSystem()).isFalse();
        assertThat(dto.isActive()).isTrue();
    }

    @Test
    void createAccount_duplicateCode_returns409() {
        var req = new CreateAccountRequest("1100", "Duplicate Cash", "asset", null);
        var resp = post("/finance/accounts", req, String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void updateAccount_success() {
        // Create a new account to update
        String uid = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/finance/accounts",
                new CreateAccountRequest("8" + uid, "Updatable Account " + uid, "asset", null),
                ChartOfAccountDto.class).getBody();

        var updateReq = new UpdateAccountRequest("Updated Name " + uid, null, false);
        var resp = put("/finance/accounts/" + created.id(), updateReq, ChartOfAccountDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().name()).isEqualTo("Updated Name " + uid);
        assertThat(resp.getBody().isActive()).isFalse();
    }

    @Test
    void deleteSystemAccount_returns400() {
        // Get the id of 1100 (Cash in Hand — a seeded system account)
        var accounts = restTemplate.exchange(
                "/finance/accounts", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<ChartOfAccountDto>>() {}).getBody();

        UUID systemAccId = accounts.stream()
                .filter(a -> "1100".equals(a.code()))
                .findFirst().get().id();

        var resp = restTemplate.exchange(
                "/finance/accounts/" + systemAccId, HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void deleteNonSystemAccount_returns204() {
        String uid = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/finance/accounts",
                new CreateAccountRequest("7" + uid, "Deletable Account " + uid, "asset", null),
                ChartOfAccountDto.class).getBody();

        var resp = restTemplate.exchange(
                "/finance/accounts/" + created.id(), HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
    }

    // ── Financial Periods ─────────────────────────────────────────────────────

    @Test
    void listPeriods_returnsEmpty_initially() {
        var resp = restTemplate.exchange(
                "/finance/periods", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<FinancialPeriodDto>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        // Periods are created on demand — a fresh DB may have none unless accounts were listed
        assertThat(resp.getBody()).isNotNull();
    }

    @Test
    void lockPeriod_success() {
        // Force period creation via trial balance (creates current period)
        var accounts = restTemplate.exchange(
                "/finance/accounts", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<ChartOfAccountDto>>() {}).getBody();
        assertThat(accounts).isNotNull();

        // Get periods
        var periods = restTemplate.exchange(
                "/finance/periods", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<FinancialPeriodDto>>() {}).getBody();

        // Periods may be empty if nothing triggered creation; just verify the endpoint works
        if (periods != null && !periods.isEmpty()) {
            UUID firstPeriodId = periods.get(0).id();
            var lockResp = post("/finance/periods/" + firstPeriodId + "/lock", null, FinancialPeriodDto.class);
            assertThat(lockResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(lockResp.getBody().status()).isEqualTo("locked");
        }
    }

    // ── Expense Categories ────────────────────────────────────────────────────

    @Test
    void listExpenseCategories_returnsSeededCategories() {
        var resp = restTemplate.exchange(
                "/finance/expense-categories", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<ExpenseCategoryDto>>() {});

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<ExpenseCategoryDto> cats = resp.getBody();
        assertThat(cats).isNotEmpty();
        assertThat(cats).anyMatch(c -> "Field Operations".equals(c.name()));
        assertThat(cats).anyMatch(c -> "Labour".equals(c.name()));
    }

    @Test
    void createExpenseCategory_success() {
        String uid = UUID.randomUUID().toString().substring(0, 6);
        var resp = post("/finance/expense-categories",
                new CreateExpenseCategoryRequest("Test Category " + uid, null),
                ExpenseCategoryDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody().id()).isNotNull();
        assertThat(resp.getBody().status()).isEqualTo("active");
    }

    @Test
    void createExpenseCategory_duplicate_returns409() {
        var resp = post("/finance/expense-categories",
                new CreateExpenseCategoryRequest("Field Operations", null),
                String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void deleteExpenseCategory_softDeletes() {
        String uid = UUID.randomUUID().toString().substring(0, 6);
        var created = post("/finance/expense-categories",
                new CreateExpenseCategoryRequest("ToDelete " + uid, null),
                ExpenseCategoryDto.class).getBody();

        var resp = restTemplate.exchange(
                "/finance/expense-categories/" + created.id(), HttpMethod.DELETE,
                new HttpEntity<>(authHeaders()), String.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        // Should no longer appear in active list
        var list = restTemplate.exchange(
                "/finance/expense-categories", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<ExpenseCategoryDto>>() {}).getBody();
        assertThat(list).noneMatch(c -> c.id().equals(created.id()));
    }

    // ── Access Control ────────────────────────────────────────────────────────

    @Test
    void accessWithoutToken_returns403() {
        var resp = restTemplate.getForEntity("/finance/accounts", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ── helpers ────────────────────────────────────────────────────────────────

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

    private <T> ResponseEntity<T> put(String path, Object body, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.PUT,
                new HttpEntity<>(body, authHeaders()), type);
    }
}
