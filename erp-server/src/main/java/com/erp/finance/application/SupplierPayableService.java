package com.erp.finance.application;

import com.erp.finance.SupplierPaymentMadeEvent;
import com.erp.finance.api.PostJournalRequest;
import com.erp.finance.domain.PaymentAllocation;
import com.erp.finance.domain.SupplierPayable;
import com.erp.finance.domain.SupplierPayment;
import com.erp.finance.infrastructure.BankAccountRepository;
import com.erp.finance.infrastructure.BankTransactionRepository;
import com.erp.finance.infrastructure.ChartOfAccountRepository;
import com.erp.finance.infrastructure.PaymentAllocationRepository;
import com.erp.finance.infrastructure.SupplierPayableRepository;
import com.erp.finance.infrastructure.SupplierPaymentRepository;
import com.erp.finance.web.dto.*;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import com.erp.procurement.SupplierBalancePort;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierPayableService {

    private final SupplierPayableRepository  payableRepository;
    private final SupplierPaymentRepository  paymentRepository;
    private final PaymentAllocationRepository allocationRepository;
    private final BankAccountRepository      bankAccountRepository;
    private final BankTransactionRepository  bankTransactionRepository;
    private final ChartOfAccountRepository   accountRepository;
    private final JournalService             journalService;
    private final SupplierBalancePort        supplierBalancePort;
    private final PlatformApi               platformApi;
    private final ApplicationEventPublisher  eventPublisher;

    // ── Create payable (called by GoodsReceivedListener for credit GRNs) ────────

    @Transactional
    public SupplierPayable createPayable(UUID supplierId, UUID sourceId, String sourceType,
                                         String sourceNumber, BigDecimal amount,
                                         LocalDate dueDate, UUID companyId) {
        SupplierPayable payable = new SupplierPayable();
        payable.setCompanyId(companyId);
        payable.setSupplierId(supplierId);
        payable.setSourceType(sourceType);
        payable.setSourceId(sourceId);
        payable.setSourceNumber(sourceNumber);
        payable.setOriginalAmount(amount);
        payable.setOutstandingBalance(amount);
        payable.setDueDate(dueDate);
        payable.setStatus("open");

        SupplierPayable saved = payableRepository.save(payable);
        log.info("Supplier payable created for supplier {} source {} {}", supplierId, sourceType, sourceNumber);
        return saved;
    }

    // ── Ageing report ────────────────────────────────────────────────────────────

    @HasPermission("finance:manage_payables")
    @Transactional(readOnly = true)
    public AgeingReportDto getAgeingReport() {
        UUID companyId = platformApi.getCurrentCompanyId();
        List<SupplierPayable> openPayables = payableRepository.findOpenPayables(companyId);

        LocalDate today = LocalDate.now();

        Map<UUID, BigDecimal[]> supplierBuckets = new LinkedHashMap<>();
        // buckets: [current, 1-30, 31-60, 61-90, 90+]
        final int IDX_CURRENT = 0, IDX_30 = 1, IDX_60 = 2, IDX_90PLUS = 3;

        for (SupplierPayable p : openPayables) {
            long days = ChronoUnit.DAYS.between(p.getDueDate(), today);
            BigDecimal[] buckets = supplierBuckets.computeIfAbsent(p.getSupplierId(),
                    k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            BigDecimal balance = p.getOutstandingBalance();

            if (days <= 0)        buckets[IDX_CURRENT] = buckets[IDX_CURRENT].add(balance);
            else if (days <= 30)  buckets[IDX_30]      = buckets[IDX_30].add(balance);
            else if (days <= 60)  buckets[IDX_60]      = buckets[IDX_60].add(balance);
            else                  buckets[IDX_90PLUS]  = buckets[IDX_90PLUS].add(balance);
        }

        List<AgeingReportDto.AgeingSupplierLine> lines = supplierBuckets.entrySet().stream()
                .map(e -> {
                    BigDecimal[] b = e.getValue();
                    BigDecimal total = Arrays.stream(b).reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new AgeingReportDto.AgeingSupplierLine(
                            e.getKey(), b[0], b[1], b[2], b[3], total);
                }).toList();

        BigDecimal currentTotal    = lines.stream().map(AgeingReportDto.AgeingSupplierLine::current).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal overdue30Total  = lines.stream().map(AgeingReportDto.AgeingSupplierLine::overdue30).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal overdue60Total  = lines.stream().map(AgeingReportDto.AgeingSupplierLine::overdue60).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal overdue90Total  = lines.stream().map(AgeingReportDto.AgeingSupplierLine::overdue90Plus).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal grandTotal      = currentTotal.add(overdue30Total).add(overdue60Total).add(overdue90Total);

        return new AgeingReportDto(currentTotal, overdue30Total, overdue60Total, overdue90Total, grandTotal, lines);
    }

    // ── List open payables ───────────────────────────────────────────────────────

    @HasPermission("finance:manage_payables")
    @Transactional(readOnly = true)
    public List<SupplierPayableDto> listPayables(UUID supplierId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        List<SupplierPayable> payables = supplierId != null
                ? payableRepository.findByCompanyIdAndSupplierIdAndStatusNot(companyId, supplierId, "voided")
                : payableRepository.findOpenPayables(companyId);
        return payables.stream().map(this::toPayableDto).toList();
    }

    // ── Record payment ───────────────────────────────────────────────────────────

    @HasPermission("finance:manage_payables")
    @Transactional
    public SupplierPaymentDto recordPayment(RecordPaymentRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        // Validate allocations total == totalAmount
        BigDecimal allocationsTotal = request.allocations().stream()
                .map(PaymentAllocationRequest::allocatedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (allocationsTotal.compareTo(request.totalAmount()) != 0) {
            throw new IllegalArgumentException(
                    "Allocations total " + allocationsTotal +
                    " does not match payment total " + request.totalAmount());
        }

        // Validate bank account is required for non-cash payments
        if (!"cash".equals(request.paymentMethod()) && request.bankAccountId() == null) {
            throw new IllegalArgumentException("bankAccountId is required for " + request.paymentMethod());
        }

        String paymentNumber = platformApi.nextDocumentNumber("SUPPLIER_PAYMENT");

        SupplierPayment payment = new SupplierPayment();
        payment.setCompanyId(companyId);
        payment.setPaymentNumber(paymentNumber);
        payment.setSupplierId(request.supplierId());
        payment.setPaymentDate(request.paymentDate());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setBankAccountId(request.bankAccountId());
        payment.setTotalAmount(request.totalAmount());
        payment.setReference(request.reference());
        payment.setNotes(request.notes());
        payment.setCreatedBy(userId);

        SupplierPayment savedPayment = paymentRepository.save(payment);

        // Process allocations
        List<PaymentAllocation> allocations = new ArrayList<>();
        for (PaymentAllocationRequest alloc : request.allocations()) {
            SupplierPayable payable = payableRepository.findByCompanyIdAndId(companyId, alloc.payableId())
                    .orElseThrow(() -> new EntityNotFoundException("Payable not found: " + alloc.payableId()));

            if (alloc.allocatedAmount().compareTo(payable.getOutstandingBalance()) > 0) {
                throw new IllegalArgumentException(
                        "Allocation " + alloc.allocatedAmount() +
                        " exceeds payable outstanding balance " + payable.getOutstandingBalance());
            }

            BigDecimal newBalance = payable.getOutstandingBalance().subtract(alloc.allocatedAmount());
            payable.setOutstandingBalance(newBalance);
            payable.setStatus(newBalance.compareTo(BigDecimal.ZERO) == 0 ? "paid" : "partial");
            payableRepository.save(payable);

            PaymentAllocation allocation = new PaymentAllocation();
            allocation.setPaymentId(savedPayment.getId());
            allocation.setPayableId(payable.getId());
            allocation.setAllocatedAmount(alloc.allocatedAmount());
            allocations.add(allocationRepository.save(allocation));
        }

        // Post journal: DR 2100 Accounts Payable, CR 1100 Cash / 1110 Bank
        UUID apAccountId = resolveAccount("2100", companyId);
        UUID cashOrBankAccountId = "cash".equals(request.paymentMethod())
                ? resolveAccount("1100", companyId)
                : resolveAccount("1110", companyId);

        String desc = "Supplier payment " + paymentNumber + " to supplier " + request.supplierId();
        PostJournalRequest journalReq = new PostJournalRequest(
                companyId, userId,
                "SUPPLIER_PAYMENT", savedPayment.getId(),
                desc, request.paymentDate(),
                List.of(
                        new PostJournalRequest.Line(
                                apAccountId,
                                request.totalAmount(), BigDecimal.ZERO,
                                null, request.supplierId(), null, desc),
                        new PostJournalRequest.Line(
                                cashOrBankAccountId,
                                BigDecimal.ZERO, request.totalAmount(),
                                null, request.supplierId(), null, desc)
                )
        );
        var journalEntry = journalService.post(journalReq);
        savedPayment.setJournalEntryId(journalEntry.getId());
        savedPayment = paymentRepository.save(savedPayment);

        // Record bank transaction if bank payment
        if (!"cash".equals(request.paymentMethod()) && request.bankAccountId() != null) {
            var bank = bankAccountRepository.findByCompanyIdAndId(companyId, request.bankAccountId())
                    .orElseThrow(() -> new EntityNotFoundException("Bank account not found: " + request.bankAccountId()));
            bank.setCurrentBalance(bank.getCurrentBalance().subtract(request.totalAmount()));
            bankAccountRepository.save(bank);

            var txn = new com.erp.finance.domain.BankTransaction();
            txn.setCompanyId(companyId);
            txn.setBankAccountId(request.bankAccountId());
            txn.setTransactionDate(request.paymentDate());
            txn.setType("payment");
            txn.setAmount(request.totalAmount());
            txn.setDescription(desc);
            txn.setSourceType("SUPPLIER_PAYMENT");
            txn.setSourceId(savedPayment.getId());
            txn.setStatementReference(request.reference());
            txn.setCreatedBy(userId);
            bankTransactionRepository.save(txn);
        }

        // Update supplier outstanding balance in procurement module
        supplierBalancePort.updateOutstandingBalance(request.supplierId(), request.totalAmount().negate());

        // Publish event
        eventPublisher.publishEvent(new SupplierPaymentMadeEvent(
                savedPayment.getId(), paymentNumber, request.supplierId(),
                companyId, request.totalAmount(), request.paymentMethod(), request.paymentDate()));

        log.info("Supplier payment {} recorded for supplier {}, amount={}", paymentNumber, request.supplierId(), request.totalAmount());

        return toPaymentDto(savedPayment, allocations);
    }

    // ── Get payment detail ───────────────────────────────────────────────────────

    @HasPermission("finance:manage_payables")
    @Transactional(readOnly = true)
    public SupplierPaymentDto getPayment(UUID paymentId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        SupplierPayment payment = paymentRepository.findByCompanyIdAndId(companyId, paymentId)
                .orElseThrow(() -> new EntityNotFoundException("Payment not found: " + paymentId));
        List<PaymentAllocation> allocations = allocationRepository.findByPaymentId(paymentId);
        return toPaymentDto(payment, allocations);
    }

    // ── List payments ────────────────────────────────────────────────────────────

    @HasPermission("finance:manage_payables")
    @Transactional(readOnly = true)
    public Page<SupplierPaymentDto> listPayments(UUID supplierId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();
        Page<SupplierPayment> page = supplierId != null
                ? paymentRepository.findByCompanyIdAndSupplierIdOrderByPaymentDateDesc(companyId, supplierId, pageable)
                : paymentRepository.findByCompanyIdOrderByPaymentDateDesc(companyId, pageable);
        return page.map(p -> toPaymentDto(p, allocationRepository.findByPaymentId(p.getId())));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────────

    private UUID resolveAccount(String code, UUID companyId) {
        return accountRepository.findByCompanyIdAndCode(companyId, code)
                .orElseThrow(() -> new IllegalStateException("System account " + code + " not found for company " + companyId))
                .getId();
    }

    private SupplierPayableDto toPayableDto(SupplierPayable p) {
        long daysOverdue = Math.max(0, ChronoUnit.DAYS.between(p.getDueDate(), LocalDate.now()));
        return new SupplierPayableDto(p.getId(), p.getCompanyId(), p.getSupplierId(),
                p.getSourceType(), p.getSourceId(), p.getSourceNumber(),
                p.getOriginalAmount(), p.getOutstandingBalance(),
                p.getDueDate(), p.getStatus(), daysOverdue, p.getCreatedAt());
    }

    private SupplierPaymentDto toPaymentDto(SupplierPayment p, List<PaymentAllocation> allocations) {
        List<SupplierPaymentDto.AllocationDto> allocationDtos = allocations.stream()
                .map(a -> {
                    String sourceNumber = payableRepository.findById(a.getPayableId())
                            .map(SupplierPayable::getSourceNumber).orElse(null);
                    return new SupplierPaymentDto.AllocationDto(a.getPayableId(), sourceNumber, a.getAllocatedAmount());
                }).toList();
        return new SupplierPaymentDto(p.getId(), p.getCompanyId(), p.getPaymentNumber(),
                p.getSupplierId(), p.getPaymentDate(), p.getPaymentMethod(), p.getBankAccountId(),
                p.getTotalAmount(), p.getReference(), p.getNotes(), p.getJournalEntryId(),
                allocationDtos, p.getCreatedAt());
    }
}
