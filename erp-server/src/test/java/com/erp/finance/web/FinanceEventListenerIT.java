package com.erp.finance.web;

import com.erp.finance.web.dto.JournalEntryDto;
import com.erp.finance.web.dto.TrialBalanceLineDto;
import com.erp.inventory.api.ItemDto;
import com.erp.inventory.web.dto.*;
import com.erp.platform.web.dto.AssignRolesRequest;
import com.erp.platform.web.dto.LoginRequest;
import com.erp.platform.web.dto.LoginResponse;
import com.erp.platform.web.dto.ProjectSiteRequest;
import com.erp.platform.web.dto.ProjectSiteResponse;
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
import static org.awaitility.Awaitility.await;
import static java.util.concurrent.TimeUnit.SECONDS;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class FinanceEventListenerIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    TestRestTemplate restTemplate;

    private String adminToken;
    private UUID itemId;
    private UUID storeId;

    @BeforeEach
    void setup() {
        var loginResp = restTemplate.postForEntity(
                "/auth/login", new LoginRequest("admin", "Admin@1234"), LoginResponse.class);
        assertThat(loginResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        adminToken = loginResp.getBody().accessToken();

        post("/platform/users/00000000-0000-0000-0000-000000000100/roles",
                new AssignRolesRequest(List.of(
                        UUID.fromString("00000000-0000-0000-0000-000000000010"),
                        UUID.fromString("00000000-0000-0000-0000-000000000011"),
                        UUID.fromString("00000000-0000-0000-0000-000000000012"))),
                String.class);

        String uid = UUID.randomUUID().toString().substring(0, 6);

        itemId = post("/inventory/items",
                new CreateItemRequest("LIT-" + uid, "Listener Test Item " + uid, null, "pcs", null),
                ItemDto.class).getBody().id();

        storeId = post("/inventory/stores",
                new CreateStoreRequest("LST-" + uid, "Listener Store " + uid, "head_office", null, "Colombo"),
                StoreDto.class).getBody().id();
    }

    // ── GoodsReceivedListener: cash payment ───────────────────────────────────

    @Test
    void confirmGRN_cash_autoPostsJournal_DR5100_CR1100() {
        GrnDetailDto grn = createAndConfirmGrn("cash", new BigDecimal("1000.00"));
        UUID grnId = grn.id();

        // listener runs async after commit — wait up to 5 seconds
        await().atMost(5, SECONDS).until(() -> !getJournalsBySource(grnId).isEmpty());

        List<JournalEntryDto> journals = getJournalsBySource(grnId);
        assertThat(journals).hasSize(1);

        JournalEntryDto entry = journals.get(0);
        assertThat(entry.sourceType()).isEqualTo("GRN");
        assertThat(entry.sourceId()).isEqualTo(grnId);
        assertThat(entry.lines()).hasSize(2);

        // Verify trial balance shows 5100 DR and 1100 CR
        List<TrialBalanceLineDto> tb = getTrialBalance();
        assertThat(tb).anyMatch(l -> "5100".equals(l.code()) && l.totalDebit().compareTo(BigDecimal.ZERO) > 0);
        assertThat(tb).anyMatch(l -> "1100".equals(l.code()) && l.totalCredit().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    void confirmGRN_credit_autoPostsJournal_DR5100_CR2100() {
        GrnDetailDto grn = createAndConfirmGrn("credit", new BigDecimal("2500.00"));
        UUID grnId = grn.id();

        await().atMost(5, SECONDS).until(() -> !getJournalsBySource(grnId).isEmpty());

        List<JournalEntryDto> journals = getJournalsBySource(grnId);
        assertThat(journals).hasSize(1);
        assertThat(journals.get(0).sourceType()).isEqualTo("GRN");

        List<TrialBalanceLineDto> tb = getTrialBalance();
        assertThat(tb).anyMatch(l -> "5100".equals(l.code()) && l.totalDebit().compareTo(BigDecimal.ZERO) > 0);
        assertThat(tb).anyMatch(l -> "2100".equals(l.code()) && l.totalCredit().compareTo(BigDecimal.ZERO) > 0);
    }

    // ── ItemsIssuedListener ───────────────────────────────────────────────────

    @Test
    void confirmIssue_autoPostsJournal_DR5400_CR1200() {
        // First receive stock (10 units @ 500)
        GrnDetailDto grn = createAndConfirmGrn("cash", new BigDecimal("500.00"));
        UUID grnId = grn.id();
        await().atMost(5, SECONDS).until(() -> !getJournalsBySource(grnId).isEmpty());

        // Create a project site
        String uid = UUID.randomUUID().toString().substring(0, 6);
        UUID projectSiteId = post("/platform/project-sites",
                new ProjectSiteRequest("PS-" + uid, "Project Site " + uid, "project", null),
                ProjectSiteResponse.class).getBody().id();

        // Issue 2 units to project site
        IssueNoteDetailDto issue = post("/inventory/issue-notes",
                new CreateIssueNoteRequest(storeId, "project_site", projectSiteId,
                        "Project Site " + uid, "Construction materials", LocalDate.now(),
                        List.of(new IssueNoteLineRequest(itemId, new BigDecimal("2"), new BigDecimal("500.00")))),
                IssueNoteDetailDto.class).getBody();

        IssueNoteDetailDto confirmed = post(
                "/inventory/issue-notes/" + issue.id() + "/confirm", null, IssueNoteDetailDto.class).getBody();

        UUID issueId = confirmed.id();
        await().atMost(5, SECONDS).until(() -> !getJournalsBySource(issueId).isEmpty());

        List<JournalEntryDto> journals = getJournalsBySource(issueId);
        assertThat(journals).hasSize(1);
        assertThat(journals.get(0).sourceType()).isEqualTo("ISSUE");

        List<TrialBalanceLineDto> tb = getTrialBalance();
        assertThat(tb).anyMatch(l -> "5400".equals(l.code()) && l.totalDebit().compareTo(BigDecimal.ZERO) > 0);
        assertThat(tb).anyMatch(l -> "1200".equals(l.code()) && l.totalCredit().compareTo(BigDecimal.ZERO) > 0);
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private GrnDetailDto createAndConfirmGrn(String paymentType, BigDecimal unitCost) {
        GrnDetailDto created = post("/inventory/grns",
                new CreateGrnRequest(null, UUID.randomUUID(), storeId,
                        LocalDate.now(), paymentType, "Listener test stock",
                        List.of(new GrnLineRequest(null, itemId,
                                new BigDecimal("10"), unitCost, null))),
                GrnDetailDto.class).getBody();
        return post("/inventory/grns/" + created.id() + "/confirm", null, GrnDetailDto.class).getBody();
    }

    private List<JournalEntryDto> getJournalsBySource(UUID sourceId) {
        var resp = restTemplate.exchange(
                "/finance/journals?sourceId=" + sourceId,
                HttpMethod.GET, new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<JournalEntryDto>>() {});
        if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) return resp.getBody();
        return List.of();
    }

    private List<TrialBalanceLineDto> getTrialBalance() {
        int year  = LocalDate.now().getYear();
        int month = LocalDate.now().getMonthValue();
        var resp = restTemplate.exchange(
                "/finance/journals/trial-balance?year=" + year + "&month=" + month,
                HttpMethod.GET, new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<TrialBalanceLineDto>>() {});
        return resp.getBody() != null ? resp.getBody() : List.of();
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
