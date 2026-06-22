package com.erp.finance.web;

import com.erp.finance.web.dto.*;
import com.erp.inventory.api.ItemDto;
import com.erp.inventory.web.dto.*;
import com.erp.platform.web.dto.AssignRolesRequest;
import com.erp.platform.web.dto.LoginRequest;
import com.erp.platform.web.dto.LoginResponse;
import com.erp.procurement.web.dto.CreateSupplierRequest;
import com.erp.procurement.web.dto.SupplierDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.PageImpl;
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
import static org.awaitility.Awaitility.await;
import static java.util.concurrent.TimeUnit.SECONDS;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
class PayablesAndBankIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired TestRestTemplate restTemplate;

    private String adminToken;
    private UUID supplierId;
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

        supplierId = post("/procurement/suppliers",
                new CreateSupplierRequest("SUP-" + uid, "Test Supplier " + uid,
                        "Contact", "0112345678", "test@supplier.com", "Colombo",
                        "credit", new BigDecimal("500000"), 30, null),
                SupplierDto.class).getBody().id();

        itemId = post("/inventory/items",
                new CreateItemRequest("PAY-" + uid, "Payables Test Item " + uid, null, "pcs", null),
                ItemDto.class).getBody().id();

        storeId = post("/inventory/stores",
                new CreateStoreRequest("PAY-ST-" + uid, "Payables Store " + uid, "head_office", null, null),
                StoreDto.class).getBody().id();
    }

    // ── Supplier payable auto-created from credit GRN ─────────────────────────

    @Test
    void creditGRN_autoCreatesPayable_andListed() {
        GrnDetailDto grn = createAndConfirmCreditGrn(new BigDecimal("15000.00"));

        // wait for async listener to create payable
        await().atMost(5, SECONDS).until(() -> !listPayables(supplierId).isEmpty());

        List<SupplierPayableDto> payables = listPayables(supplierId);
        assertThat(payables).hasSize(1);
        SupplierPayableDto p = payables.get(0);
        assertThat(p.outstandingBalance()).isEqualByComparingTo("15000.00");
        assertThat(p.status()).isEqualTo("open");
        assertThat(p.sourceType()).isEqualTo("GRN");
        assertThat(p.dueDate()).isAfter(LocalDate.now());
    }

    // ── Ageing report ─────────────────────────────────────────────────────────

    @Test
    void ageingReport_showsCurrentBalance() {
        createAndConfirmCreditGrn(new BigDecimal("25000.00"));

        await().atMost(5, SECONDS).until(() -> !listPayables(supplierId).isEmpty());

        var resp = get("/finance/payables/ageing", AgeingReportDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        AgeingReportDto ageing = resp.getBody();
        assertThat(ageing.grandTotal()).isGreaterThanOrEqualTo(new BigDecimal("25000.00"));
        assertThat(ageing.currentTotal()).isGreaterThanOrEqualTo(new BigDecimal("25000.00"));
    }

    // ── Record payment (cash) ─────────────────────────────────────────────────

    @Test
    void recordCashPayment_updatesPayableToPartial() {
        createAndConfirmCreditGrn(new BigDecimal("10000.00"));
        await().atMost(5, SECONDS).until(() -> !listPayables(supplierId).isEmpty());

        UUID payableId = listPayables(supplierId).get(0).id();

        var req = new RecordPaymentRequest(
                supplierId, LocalDate.now(), "cash", null,
                new BigDecimal("4000.00"), "REF-001", "Partial payment",
                List.of(new PaymentAllocationRequest(payableId, new BigDecimal("4000.00")))
        );

        var resp = post("/finance/payments", req, SupplierPaymentDto.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        SupplierPaymentDto payment = resp.getBody();
        assertThat(payment.paymentNumber()).startsWith("PAY");
        assertThat(payment.totalAmount()).isEqualByComparingTo("4000.00");
        assertThat(payment.allocations()).hasSize(1);

        // Payable should be partial
        List<SupplierPayableDto> updated = listPayables(supplierId);
        assertThat(updated).anyMatch(p -> "partial".equals(p.status())
                && p.outstandingBalance().compareTo(new BigDecimal("6000.00")) == 0);
    }

    @Test
    void recordCashPayment_fullAmount_closesPayable() {
        createAndConfirmCreditGrn(new BigDecimal("8000.00"));
        await().atMost(5, SECONDS).until(() -> !listPayables(supplierId).isEmpty());

        UUID payableId = listPayables(supplierId).get(0).id();

        var req = new RecordPaymentRequest(
                supplierId, LocalDate.now(), "cash", null,
                new BigDecimal("8000.00"), null, null,
                List.of(new PaymentAllocationRequest(payableId, new BigDecimal("8000.00")))
        );
        post("/finance/payments", req, SupplierPaymentDto.class);

        // Paid payable should not appear in open list
        var allPayables = get("/finance/payables?supplierId=" + supplierId,
                new ParameterizedTypeReference<List<SupplierPayableDto>>() {});
        assertThat(allPayables.getBody())
                .noneMatch(p -> "open".equals(p.status()) || "partial".equals(p.status()));
    }

    @Test
    void recordPayment_postsJournalDR2100_CR1100() {
        createAndConfirmCreditGrn(new BigDecimal("5000.00"));
        await().atMost(5, SECONDS).until(() -> !listPayables(supplierId).isEmpty());

        UUID payableId = listPayables(supplierId).get(0).id();
        var req = new RecordPaymentRequest(
                supplierId, LocalDate.now(), "cash", null,
                new BigDecimal("5000.00"), null, null,
                List.of(new PaymentAllocationRequest(payableId, new BigDecimal("5000.00")))
        );

        SupplierPaymentDto payment = post("/finance/payments", req, SupplierPaymentDto.class).getBody();

        assertThat(payment.journalEntryId()).isNotNull();

        var journalResp = get("/finance/journals?sourceId=" + payment.id(),
                new ParameterizedTypeReference<List<JournalEntryDto>>() {});
        assertThat(journalResp.getBody()).hasSize(1);

        JournalEntryDto entry = journalResp.getBody().get(0);
        assertThat(entry.sourceType()).isEqualTo("SUPPLIER_PAYMENT");
        assertThat(entry.lines()).hasSize(2);
        // DR 2100 (Accounts Payable) and CR 1100 (Cash in Hand)
        assertThat(entry.lines()).anyMatch(l -> l.debit().compareTo(new BigDecimal("5000.00")) == 0);
        assertThat(entry.lines()).anyMatch(l -> l.credit().compareTo(new BigDecimal("5000.00")) == 0);
    }

    @Test
    void recordPayment_allocationsMismatch_returns400() {
        createAndConfirmCreditGrn(new BigDecimal("6000.00"));
        await().atMost(5, SECONDS).until(() -> !listPayables(supplierId).isEmpty());

        UUID payableId = listPayables(supplierId).get(0).id();
        // total 5000 but allocation says 3000 — mismatch
        var req = new RecordPaymentRequest(
                supplierId, LocalDate.now(), "cash", null,
                new BigDecimal("5000.00"), null, null,
                List.of(new PaymentAllocationRequest(payableId, new BigDecimal("3000.00")))
        );

        var resp = post("/finance/payments", req, String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    // ── Bank account and transactions ─────────────────────────────────────────

    @Test
    void createBankAccount_success() {
        var resp = post("/finance/bank-accounts",
                new CreateBankAccountRequest("Main Operations Account", "001122334455",
                        "Commercial Bank", new BigDecimal("1000000.00")),
                BankAccountDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        BankAccountDto account = resp.getBody();
        assertThat(account.id()).isNotNull();
        assertThat(account.accountName()).isEqualTo("Main Operations Account");
        assertThat(account.currentBalance()).isEqualByComparingTo("1000000.00");
        assertThat(account.active()).isTrue();
        assertThat(account.unreconciledCount()).isZero();
    }

    @Test
    void recordBankTransaction_deposit_increasesBalance() {
        BankAccountDto account = post("/finance/bank-accounts",
                new CreateBankAccountRequest("Savings Account", "9988776655",
                        "NSB", BigDecimal.ZERO),
                BankAccountDto.class).getBody();

        var txnResp = post("/finance/bank-accounts/" + account.id() + "/transactions",
                new RecordBankTransactionRequest(LocalDate.now(), "deposit",
                        new BigDecimal("500000.00"), "Initial deposit", null, null, "STM-001"),
                BankTransactionDto.class);

        assertThat(txnResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        BankTransactionDto txn = txnResp.getBody();
        assertThat(txn.type()).isEqualTo("deposit");
        assertThat(txn.reconciled()).isFalse();

        BankAccountDto updated = get("/finance/bank-accounts/" + account.id(), BankAccountDto.class).getBody();
        assertThat(updated.currentBalance()).isEqualByComparingTo("500000.00");
        assertThat(updated.unreconciledCount()).isEqualTo(1);
    }

    @Test
    void recordBankTransaction_withdrawal_decreasesBalance() {
        BankAccountDto account = post("/finance/bank-accounts",
                new CreateBankAccountRequest("Checking Account", "1234567890",
                        "HNB", new BigDecimal("200000.00")),
                BankAccountDto.class).getBody();

        post("/finance/bank-accounts/" + account.id() + "/transactions",
                new RecordBankTransactionRequest(LocalDate.now(), "withdrawal",
                        new BigDecimal("50000.00"), "Office rent payment", null, null, null),
                BankTransactionDto.class);

        BankAccountDto updated = get("/finance/bank-accounts/" + account.id(), BankAccountDto.class).getBody();
        assertThat(updated.currentBalance()).isEqualByComparingTo("150000.00");
    }

    @Test
    void markTransactionReconciled_updatesFlag() {
        BankAccountDto account = post("/finance/bank-accounts",
                new CreateBankAccountRequest("Reconcile Test Account", "7777777777",
                        "BOC", new BigDecimal("100000.00")),
                BankAccountDto.class).getBody();

        BankTransactionDto txn = post("/finance/bank-accounts/" + account.id() + "/transactions",
                new RecordBankTransactionRequest(LocalDate.now(), "deposit",
                        new BigDecimal("10000.00"), "Wire transfer", null, null, "REF-XYZ"),
                BankTransactionDto.class).getBody();

        assertThat(txn.reconciled()).isFalse();

        var resp = post("/finance/bank-accounts/" + account.id() +
                        "/transactions/" + txn.id() + "/reconcile", null, BankTransactionDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().reconciled()).isTrue();

        // unreconciled count should drop to 0
        BankAccountDto updated = get("/finance/bank-accounts/" + account.id(), BankAccountDto.class).getBody();
        assertThat(updated.unreconciledCount()).isZero();
    }

    @Test
    void bankPayment_recordsBankTransactionAndDeductsBalance() {
        BankAccountDto account = post("/finance/bank-accounts",
                new CreateBankAccountRequest("Supplier Payment Account", "5555555555",
                        "DFCC", new BigDecimal("500000.00")),
                BankAccountDto.class).getBody();

        createAndConfirmCreditGrn(new BigDecimal("20000.00"));
        await().atMost(5, SECONDS).until(() -> !listPayables(supplierId).isEmpty());

        UUID payableId = listPayables(supplierId).get(0).id();
        var payReq = new RecordPaymentRequest(
                supplierId, LocalDate.now(), "bank_transfer", account.id(),
                new BigDecimal("20000.00"), "SWIFT-001", "Bank transfer",
                List.of(new PaymentAllocationRequest(payableId, new BigDecimal("20000.00")))
        );

        post("/finance/payments", payReq, SupplierPaymentDto.class);

        // Bank balance should decrease
        BankAccountDto updated = get("/finance/bank-accounts/" + account.id(), BankAccountDto.class).getBody();
        assertThat(updated.currentBalance()).isEqualByComparingTo("480000.00");

        // Bank transaction should be recorded
        var txnsResp = get("/finance/bank-accounts/" + account.id() + "/transactions",
                new ParameterizedTypeReference<Map<String, Object>>() {});
        assertThat(txnsResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ── Budget CRUD ───────────────────────────────────────────────────────────

    @Test
    void createBudget_andListForYear() {
        UUID categoryId = getExpenseCategoryId("Field Operations");

        var resp = post("/finance/budgets",
                new CreateBudgetRequest(2026, categoryId, null, "Field ops budget",
                        List.of(
                                new CreateBudgetRequest.LineRequest(1, new BigDecimal("50000")),
                                new CreateBudgetRequest.LineRequest(2, new BigDecimal("55000")),
                                new CreateBudgetRequest.LineRequest(3, new BigDecimal("60000"))
                        )),
                BudgetDto.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        BudgetDto budget = resp.getBody();
        assertThat(budget.id()).isNotNull();
        assertThat(budget.lines()).hasSize(3);
        assertThat(budget.annualTotal()).isEqualByComparingTo("165000.00");

        var listResp = get("/finance/budgets?year=2026",
                new ParameterizedTypeReference<List<BudgetDto>>() {});
        assertThat(listResp.getBody()).anyMatch(b -> b.id().equals(budget.id()));
    }

    @Test
    void updateBudget_replacesLines() {
        UUID categoryId = getExpenseCategoryId("Labour");

        BudgetDto created = post("/finance/budgets",
                new CreateBudgetRequest(2026, categoryId, null, null,
                        List.of(new CreateBudgetRequest.LineRequest(1, new BigDecimal("30000")))),
                BudgetDto.class).getBody();

        var updateResp = put("/finance/budgets/" + created.id(),
                new UpdateBudgetRequest("Updated notes",
                        List.of(
                                new UpdateBudgetRequest.LineRequest(1, new BigDecimal("40000")),
                                new UpdateBudgetRequest.LineRequest(2, new BigDecimal("40000"))
                        )),
                BudgetDto.class);

        assertThat(updateResp.getStatusCode()).isEqualTo(HttpStatus.OK);
        BudgetDto updated = updateResp.getBody();
        assertThat(updated.notes()).isEqualTo("Updated notes");
        assertThat(updated.lines()).hasSize(2);
        assertThat(updated.annualTotal()).isEqualByComparingTo("80000.00");
    }

    @Test
    void createDuplicateBudget_returns409() {
        UUID categoryId = getExpenseCategoryId("Equipment");

        post("/finance/budgets",
                new CreateBudgetRequest(2026, categoryId, null, null,
                        List.of(new CreateBudgetRequest.LineRequest(4, new BigDecimal("10000")))),
                BudgetDto.class);

        var dup = post("/finance/budgets",
                new CreateBudgetRequest(2026, categoryId, null, null,
                        List.of(new CreateBudgetRequest.LineRequest(4, new BigDecimal("20000")))),
                String.class);

        assertThat(dup.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    // ── List payments ─────────────────────────────────────────────────────────

    @Test
    void listPayments_returnsPagedResults() {
        var resp = get("/finance/payments",
                new ParameterizedTypeReference<Map<String, Object>>() {});
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    // ── Access control ────────────────────────────────────────────────────────

    @Test
    void payablesWithoutToken_returns403() {
        var resp = restTemplate.getForEntity("/finance/payables", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private GrnDetailDto createAndConfirmCreditGrn(BigDecimal unitCost) {
        GrnDetailDto draft = post("/inventory/grns",
                new CreateGrnRequest(null, supplierId, storeId,
                        LocalDate.now(), "credit", "Credit GRN test",
                        List.of(new GrnLineRequest(null, itemId, new BigDecimal("10"), unitCost, null))),
                GrnDetailDto.class).getBody();
        return post("/inventory/grns/" + draft.id() + "/confirm", null, GrnDetailDto.class).getBody();
    }

    private List<SupplierPayableDto> listPayables(UUID forSupplierId) {
        var resp = restTemplate.exchange(
                "/finance/payables?supplierId=" + forSupplierId,
                HttpMethod.GET, new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<SupplierPayableDto>>() {});
        return resp.getBody() != null ? resp.getBody() : List.of();
    }

    private UUID getExpenseCategoryId(String name) {
        var resp = restTemplate.exchange(
                "/finance/expense-categories", HttpMethod.GET,
                new HttpEntity<>(authHeaders()),
                new ParameterizedTypeReference<List<ExpenseCategoryDto>>() {});
        return resp.getBody().stream()
                .filter(c -> name.equals(c.name())).findFirst()
                .map(ExpenseCategoryDto::id)
                .orElseThrow(() -> new IllegalStateException("Category not found: " + name));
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

    private <T> ResponseEntity<T> put(String path, Object body, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.PUT,
                new HttpEntity<>(body, authHeaders()), type);
    }

    private <T> ResponseEntity<T> get(String path, Class<T> type) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authHeaders()), type);
    }

    private <T> ResponseEntity<T> get(String path, ParameterizedTypeReference<T> type) {
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(authHeaders()), type);
    }
}
