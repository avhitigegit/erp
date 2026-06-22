package com.erp.finance.application;

import com.erp.finance.domain.SupplierPayable;
import com.erp.finance.infrastructure.*;
import com.erp.finance.web.dto.AgeingReportDto;
import com.erp.platform.api.PlatformApi;
import com.erp.procurement.SupplierBalancePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SupplierPayableServiceTest {

    @Mock SupplierPayableRepository  payableRepository;
    @Mock SupplierPaymentRepository  paymentRepository;
    @Mock PaymentAllocationRepository allocationRepository;
    @Mock BankAccountRepository      bankAccountRepository;
    @Mock BankTransactionRepository  bankTransactionRepository;
    @Mock ChartOfAccountRepository   accountRepository;
    @Mock JournalService             journalService;
    @Mock SupplierBalancePort        supplierBalancePort;
    @Mock PlatformApi               platformApi;
    @Mock ApplicationEventPublisher  eventPublisher;

    @InjectMocks SupplierPayableService service;

    private final UUID companyId   = UUID.randomUUID();
    private final UUID supplierA   = UUID.randomUUID();
    private final UUID supplierB   = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(platformApi.getCurrentCompanyId()).thenReturn(companyId);
    }

    // ── ageing report ────────────────────────────────────────────────────────────

    @Test
    void ageingReport_bucketsCorrectly() {
        LocalDate today = LocalDate.now();

        // current (not yet overdue)
        SupplierPayable current = payable(supplierA, "100.00", today.plusDays(5));
        // 1-30 days overdue
        SupplierPayable overdue15 = payable(supplierA, "200.00", today.minusDays(15));
        // 31-60 days overdue
        SupplierPayable overdue45 = payable(supplierB, "300.00", today.minusDays(45));
        // 90+ days overdue
        SupplierPayable overdue100 = payable(supplierB, "400.00", today.minusDays(100));

        when(payableRepository.findOpenPayables(companyId))
                .thenReturn(List.of(current, overdue15, overdue45, overdue100));

        AgeingReportDto report = service.getAgeingReport();

        assertThat(report.currentTotal()).isEqualByComparingTo("100.00");
        assertThat(report.overdue30Total()).isEqualByComparingTo("200.00");
        assertThat(report.overdue60Total()).isEqualByComparingTo("300.00");
        assertThat(report.overdue90PlusTotal()).isEqualByComparingTo("400.00");
        assertThat(report.grandTotal()).isEqualByComparingTo("1000.00");
    }

    @Test
    void ageingReport_groupsBySupplier() {
        LocalDate today = LocalDate.now();

        when(payableRepository.findOpenPayables(companyId)).thenReturn(List.of(
                payable(supplierA, "500.00", today.plusDays(1)),
                payable(supplierA, "250.00", today.minusDays(10)),
                payable(supplierB, "750.00", today.minusDays(50))
        ));

        AgeingReportDto report = service.getAgeingReport();

        assertThat(report.bySupplier()).hasSize(2);

        AgeingReportDto.AgeingSupplierLine lineA = report.bySupplier().stream()
                .filter(l -> l.supplierId().equals(supplierA)).findFirst().orElseThrow();
        assertThat(lineA.current()).isEqualByComparingTo("500.00");
        assertThat(lineA.overdue30()).isEqualByComparingTo("250.00");
        assertThat(lineA.total()).isEqualByComparingTo("750.00");

        AgeingReportDto.AgeingSupplierLine lineB = report.bySupplier().stream()
                .filter(l -> l.supplierId().equals(supplierB)).findFirst().orElseThrow();
        assertThat(lineB.overdue60()).isEqualByComparingTo("750.00");
    }

    @Test
    void ageingReport_emptyPayables_returnsZeroes() {
        when(payableRepository.findOpenPayables(companyId)).thenReturn(List.of());

        AgeingReportDto report = service.getAgeingReport();

        assertThat(report.grandTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(report.bySupplier()).isEmpty();
    }

    @Test
    void createPayable_persistsWithCorrectFields() {
        UUID sourceId = UUID.randomUUID();
        LocalDate dueDate = LocalDate.now().plusDays(30);

        SupplierPayable saved = payable(supplierA, "5000.00", dueDate);
        saved.setSourceType("GRN");
        saved.setSourceNumber("GRN-2026-0001");
        when(payableRepository.save(org.mockito.ArgumentMatchers.any())).thenReturn(saved);

        SupplierPayable result = service.createPayable(
                supplierA, sourceId, "GRN", "GRN-2026-0001",
                new BigDecimal("5000.00"), dueDate, companyId);

        assertThat(result.getOutstandingBalance()).isEqualByComparingTo("5000.00");
        assertThat(result.getStatus()).isEqualTo("open");
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private SupplierPayable payable(UUID supplierId, String amount, LocalDate dueDate) {
        SupplierPayable p = new SupplierPayable();
        p.setId(UUID.randomUUID());
        p.setCompanyId(companyId);
        p.setSupplierId(supplierId);
        p.setSourceType("GRN");
        p.setSourceId(UUID.randomUUID());
        p.setOriginalAmount(new BigDecimal(amount));
        p.setOutstandingBalance(new BigDecimal(amount));
        p.setDueDate(dueDate);
        p.setStatus("open");
        return p;
    }
}
