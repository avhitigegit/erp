package com.erp.finance.application;

import com.erp.finance.api.PostJournalRequest;
import com.erp.finance.domain.PettyCashFloat;
import com.erp.finance.domain.PettyCashReplenishment;
import com.erp.finance.domain.PettyCashVoucher;
import com.erp.finance.infrastructure.ChartOfAccountRepository;
import com.erp.finance.infrastructure.PettyCashFloatRepository;
import com.erp.finance.infrastructure.PettyCashReplenishmentRepository;
import com.erp.finance.infrastructure.PettyCashVoucherRepository;
import com.erp.finance.web.dto.*;
import com.erp.platform.api.ApprovalCompletedEvent;
import com.erp.platform.api.ApprovalRejectedEvent;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PettyCashService {

    private static final String DOC_TYPE        = "PETTY_CASH_VOUCHER";
    private static final String FLOAT_THRESHOLD = "0.20"; // 20% triggers replenishment

    private final PettyCashFloatRepository       floatRepository;
    private final PettyCashVoucherRepository     voucherRepository;
    private final PettyCashReplenishmentRepository replenishmentRepository;
    private final ChartOfAccountRepository       accountRepository;
    private final JournalService                 journalService;
    private final PlatformApi                    platformApi;

    // ── Floats ────────────────────────────────────────────────────────────────

    @HasPermission("finance:view_ledger")
    @Transactional
    public FloatDto createFloat(CreateFloatRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();

        PettyCashFloat pf = new PettyCashFloat();
        pf.setCompanyId(companyId);
        pf.setCustodianUserId(request.custodianUserId());
        pf.setCustodianName(request.custodianName());
        pf.setFloatLimit(request.floatLimit());
        pf.setCurrentBalance(request.floatLimit());   // initialised with full limit

        return toFloatDto(floatRepository.save(pf), List.of());
    }

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public List<FloatDto> listFloats() {
        UUID companyId = platformApi.getCurrentCompanyId();
        return floatRepository.findByCompanyIdOrderByCreatedAtDesc(companyId)
                .stream()
                .map(pf -> toFloatDto(pf, voucherRepository
                        .findByFloatIdAndStatusOrderByCreatedAtDesc(pf.getId(), "pending_approval")))
                .toList();
    }

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public FloatDto getFloat(UUID floatId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PettyCashFloat pf = findOwnedFloat(floatId, companyId);
        List<PettyCashVoucher> pending = voucherRepository
                .findByFloatIdAndStatusOrderByCreatedAtDesc(floatId, "pending_approval");
        return toFloatDto(pf, pending);
    }

    // ── Vouchers ──────────────────────────────────────────────────────────────

    @HasPermission("finance:view_ledger")
    @Transactional
    public VoucherDetailDto createVoucher(UUID floatId, CreateVoucherRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();
        PettyCashFloat pf = findOwnedFloat(floatId, companyId);

        if (!"active".equals(pf.getStatus())) {
            throw new IllegalStateException("Float is not active");
        }
        if (request.amount().compareTo(pf.getCurrentBalance()) > 0) {
            throw new IllegalArgumentException(
                    "Voucher amount " + request.amount() +
                    " exceeds float balance " + pf.getCurrentBalance());
        }

        String voucherNumber = platformApi.nextDocumentNumber(DOC_TYPE);

        PettyCashVoucher voucher = new PettyCashVoucher();
        voucher.setCompanyId(companyId);
        voucher.setVoucherNumber(voucherNumber);
        voucher.setFloatId(floatId);
        voucher.setVoucherDate(request.voucherDate());
        voucher.setPayee(request.payee());
        voucher.setCategoryId(request.categoryId());
        voucher.setProjectSiteId(request.projectSiteId());
        voucher.setAmount(request.amount());
        voucher.setDescription(request.description());
        voucher.setReceiptAttachmentId(request.receiptAttachmentId());
        voucher.setCreatedBy(userId);

        PettyCashVoucher saved = voucherRepository.save(voucher);

        UUID instanceId = platformApi.initiateApproval(
                DOC_TYPE, saved.getId(), voucherNumber, request.amount());
        saved.setApprovalInstanceId(instanceId);

        return toVoucherDetailDto(voucherRepository.save(saved));
    }

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public List<VoucherSummaryDto> listVouchers(UUID floatId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        findOwnedFloat(floatId, companyId); // ownership check
        return voucherRepository.findByFloatIdOrderByCreatedAtDesc(floatId)
                .stream().map(this::toVoucherSummaryDto).toList();
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public VoucherDetailDto voidVoucher(UUID voucherId, String reason) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        PettyCashVoucher voucher = voucherRepository.findByCompanyIdAndId(companyId, voucherId)
                .orElseThrow(() -> new EntityNotFoundException("Voucher not found: " + voucherId));

        if ("voided".equals(voucher.getStatus()) || "rejected".equals(voucher.getStatus())) {
            throw new IllegalStateException("Voucher already " + voucher.getStatus());
        }

        if ("approved".equals(voucher.getStatus()) && voucher.getJournalEntryId() != null) {
            // Reverse the journal entry
            journalService.reverseInternal(voucher.getJournalEntryId(),
                    "Void petty cash voucher " + voucher.getVoucherNumber() + ": " + reason,
                    companyId, userId);
            // Restore float balance
            PettyCashFloat pf = findOwnedFloat(voucher.getFloatId(), companyId);
            pf.setCurrentBalance(pf.getCurrentBalance().add(voucher.getAmount()));
            floatRepository.save(pf);
        }

        voucher.setStatus("voided");
        return toVoucherDetailDto(voucherRepository.save(voucher));
    }

    // ── Approval callbacks ─────────────────────────────────────────────────────

    @EventListener
    @Transactional
    public void onApprovalCompleted(ApprovalCompletedEvent event) {
        if (!DOC_TYPE.equals(event.documentType())) return;

        voucherRepository.findById(event.documentId()).ifPresent(voucher -> {
            PettyCashFloat pf = floatRepository.findById(voucher.getFloatId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Float not found: " + voucher.getFloatId()));

            // Deduct float balance
            pf.setCurrentBalance(pf.getCurrentBalance().subtract(voucher.getAmount()));
            floatRepository.save(pf);

            // Post journal: DR 5200 Petty Cash Expense / CR 1100 Cash in Hand
            UUID expenseAccountId = resolveAccount("5200", voucher.getCompanyId());
            UUID cashAccountId    = resolveAccount("1100", voucher.getCompanyId());

            String desc = "Petty cash voucher " + voucher.getVoucherNumber() +
                    " — " + voucher.getDescription();

            PostJournalRequest req = new PostJournalRequest(
                    voucher.getCompanyId(), null,
                    "PETTY_CASH", voucher.getId(),
                    desc, LocalDate.now(),
                    List.of(
                            new PostJournalRequest.Line(
                                    expenseAccountId,
                                    voucher.getAmount(), BigDecimal.ZERO,
                                    voucher.getProjectSiteId(), null, null, desc),
                            new PostJournalRequest.Line(
                                    cashAccountId,
                                    BigDecimal.ZERO, voucher.getAmount(),
                                    null, null, null, desc)
                    )
            );

            var journalEntry = journalService.post(req);
            voucher.setJournalEntryId(journalEntry.getId());
            voucher.setStatus("approved");
            voucherRepository.save(voucher);

            log.info("Petty cash voucher {} approved, journal {} posted",
                    voucher.getVoucherNumber(), journalEntry.getEntryNumber());
        });
    }

    @EventListener
    @Transactional
    public void onApprovalRejected(ApprovalRejectedEvent event) {
        if (!DOC_TYPE.equals(event.documentType())) return;
        voucherRepository.findById(event.documentId()).ifPresent(voucher -> {
            voucher.setStatus("rejected");
            voucherRepository.save(voucher);
            log.info("Petty cash voucher {} rejected", voucher.getVoucherNumber());
        });
    }

    // ── Replenishment ─────────────────────────────────────────────────────────

    @HasPermission("finance:view_ledger")
    @Transactional
    public ReplenishmentDto requestReplenishment(UUID floatId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        PettyCashFloat pf = findOwnedFloat(floatId, companyId);

        BigDecimal threshold = pf.getFloatLimit()
                .multiply(new BigDecimal(FLOAT_THRESHOLD));
        if (pf.getCurrentBalance().compareTo(threshold) > 0) {
            throw new IllegalStateException(
                    "Float balance " + pf.getCurrentBalance() +
                    " is above 20% threshold " + threshold + "; replenishment not needed yet");
        }

        BigDecimal replenishAmount = pf.getFloatLimit().subtract(pf.getCurrentBalance());

        PettyCashReplenishment r = new PettyCashReplenishment();
        r.setCompanyId(companyId);
        r.setFloatId(floatId);
        r.setAmount(replenishAmount);

        return toReplenishmentDto(replenishmentRepository.save(r));
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public ReplenishmentDto completeReplenishment(UUID replenishmentId,
                                                  CompleteReplenishmentRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        PettyCashReplenishment r = replenishmentRepository
                .findByCompanyIdAndId(companyId, replenishmentId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Replenishment not found: " + replenishmentId));

        if (!"pending".equals(r.getStatus())) {
            throw new IllegalStateException("Replenishment is already " + r.getStatus());
        }

        PettyCashFloat pf = findOwnedFloat(r.getFloatId(), companyId);

        // Determine debit/credit accounts
        // Float receives cash (DR 1100) from bank (CR 1110) or company cash pool (CR 3100)
        UUID cashInHandId = resolveAccount("1100", companyId);
        UUID sourceAccountId = "bank".equals(request.paidFrom())
                ? resolveAccount("1110", companyId)   // CR Bank Account
                : resolveAccount("3100", companyId);  // CR Retained Earnings (internal transfer)

        String desc = "Petty cash replenishment for float " + pf.getCustodianName();

        PostJournalRequest req = new PostJournalRequest(
                companyId, userId,
                "PETTY_CASH_REPLENISHMENT", r.getId(),
                desc, LocalDate.now(),
                List.of(
                        new PostJournalRequest.Line(
                                cashInHandId,
                                r.getAmount(), BigDecimal.ZERO,
                                null, null, null, desc),
                        new PostJournalRequest.Line(
                                sourceAccountId,
                                BigDecimal.ZERO, r.getAmount(),
                                null, null, null, desc)
                )
        );
        journalService.post(req);

        // Top up float balance
        pf.setCurrentBalance(pf.getCurrentBalance().add(r.getAmount()));
        floatRepository.save(pf);

        r.setPaidFrom(request.paidFrom());
        r.setBankAccountId(request.bankAccountId());
        r.setStatus("completed");
        r.setCompletedAt(Instant.now());
        r.setCompletedBy(userId);

        return toReplenishmentDto(replenishmentRepository.save(r));
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private PettyCashFloat findOwnedFloat(UUID floatId, UUID companyId) {
        return floatRepository.findByCompanyIdAndId(companyId, floatId)
                .orElseThrow(() -> new EntityNotFoundException("Float not found: " + floatId));
    }

    private UUID resolveAccount(String code, UUID companyId) {
        return accountRepository.findByCompanyIdAndCode(companyId, code)
                .orElseThrow(() -> new IllegalStateException(
                        "System account " + code + " not found for company " + companyId))
                .getId();
    }

    private FloatDto toFloatDto(PettyCashFloat pf, List<PettyCashVoucher> pending) {
        return new FloatDto(pf.getId(), pf.getCompanyId(), pf.getCustodianUserId(),
                pf.getCustodianName(), pf.getFloatLimit(), pf.getCurrentBalance(),
                pf.getStatus(), pf.getCreatedAt(),
                pending.stream().map(this::toVoucherSummaryDto).toList());
    }

    private VoucherSummaryDto toVoucherSummaryDto(PettyCashVoucher v) {
        return new VoucherSummaryDto(v.getId(), v.getVoucherNumber(),
                v.getVoucherDate(), v.getPayee(), v.getAmount(), v.getStatus());
    }

    private VoucherDetailDto toVoucherDetailDto(PettyCashVoucher v) {
        return new VoucherDetailDto(v.getId(), v.getCompanyId(), v.getVoucherNumber(),
                v.getFloatId(), v.getVoucherDate(), v.getPayee(), v.getCategoryId(),
                v.getProjectSiteId(), v.getAmount(), v.getDescription(),
                v.getReceiptAttachmentId(), v.getStatus(), v.getApprovalInstanceId(),
                v.getJournalEntryId(), v.getCreatedBy(), v.getCreatedAt());
    }

    private ReplenishmentDto toReplenishmentDto(PettyCashReplenishment r) {
        return new ReplenishmentDto(r.getId(), r.getCompanyId(), r.getFloatId(),
                r.getAmount(), r.getRequestedAt(), r.getPaidFrom(), r.getBankAccountId(),
                r.getStatus(), r.getCompletedAt(), r.getCompletedBy());
    }
}
