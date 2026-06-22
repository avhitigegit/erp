package com.erp.finance.application;

import com.erp.finance.domain.BankAccount;
import com.erp.finance.domain.BankTransaction;
import com.erp.finance.infrastructure.BankAccountRepository;
import com.erp.finance.infrastructure.BankTransactionRepository;
import com.erp.finance.web.dto.*;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BankAccountService {

    private final BankAccountRepository     bankAccountRepository;
    private final BankTransactionRepository bankTransactionRepository;
    private final PlatformApi              platformApi;

    // ── Bank accounts ─────────────────────────────────────────────────────────

    @HasPermission("finance:manage_payables")
    @Transactional
    public BankAccountDto createAccount(CreateBankAccountRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();

        BankAccount account = new BankAccount();
        account.setCompanyId(companyId);
        account.setAccountName(request.accountName());
        account.setAccountNumber(request.accountNumber());
        account.setBankName(request.bankName());
        account.setCurrentBalance(request.openingBalance() != null ? request.openingBalance() : BigDecimal.ZERO);

        BankAccount saved = bankAccountRepository.save(account);
        log.info("Bank account created: {} ({})", saved.getAccountName(), saved.getId());
        return toAccountDto(saved);
    }

    @HasPermission("finance:manage_payables")
    @Transactional(readOnly = true)
    public List<BankAccountDto> listAccounts() {
        UUID companyId = platformApi.getCurrentCompanyId();
        return bankAccountRepository.findByCompanyId(companyId)
                .stream().map(this::toAccountDto).toList();
    }

    @HasPermission("finance:manage_payables")
    @Transactional(readOnly = true)
    public BankAccountDto getAccount(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return toAccountDto(findOwned(id, companyId));
    }

    @HasPermission("finance:manage_payables")
    @Transactional
    public BankAccountDto deactivateAccount(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        BankAccount account = findOwned(id, companyId);
        account.setActive(false);
        return toAccountDto(bankAccountRepository.save(account));
    }

    // ── Bank transactions ─────────────────────────────────────────────────────

    @HasPermission("finance:manage_payables")
    @Transactional
    public BankTransactionDto recordTransaction(UUID accountId, RecordBankTransactionRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        UUID userId    = platformApi.getCurrentUserId();

        BankAccount account = findOwned(accountId, companyId);

        // Update running balance: deposits/receipts add; withdrawals/payments subtract
        boolean isCredit = "deposit".equals(request.type()) || "receipt".equals(request.type());
        if (isCredit) {
            account.setCurrentBalance(account.getCurrentBalance().add(request.amount()));
        } else {
            account.setCurrentBalance(account.getCurrentBalance().subtract(request.amount()));
        }
        bankAccountRepository.save(account);

        BankTransaction txn = new BankTransaction();
        txn.setCompanyId(companyId);
        txn.setBankAccountId(accountId);
        txn.setTransactionDate(request.transactionDate());
        txn.setType(request.type());
        txn.setAmount(request.amount());
        txn.setDescription(request.description());
        txn.setSourceType(request.sourceType());
        txn.setSourceId(request.sourceId());
        txn.setStatementReference(request.statementReference());
        txn.setCreatedBy(userId);

        return toTransactionDto(bankTransactionRepository.save(txn));
    }

    @HasPermission("finance:manage_payables")
    @Transactional(readOnly = true)
    public Page<BankTransactionDto> listTransactions(UUID accountId, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();
        findOwned(accountId, companyId); // ownership check
        return bankTransactionRepository
                .findByCompanyIdAndBankAccountIdOrderByTransactionDateDesc(companyId, accountId, pageable)
                .map(this::toTransactionDto);
    }

    @HasPermission("finance:manage_payables")
    @Transactional
    public BankTransactionDto markReconciled(UUID accountId, UUID transactionId) {
        UUID companyId = platformApi.getCurrentCompanyId();
        findOwned(accountId, companyId); // ownership check
        BankTransaction txn = bankTransactionRepository.findByCompanyIdAndId(companyId, transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaction not found: " + transactionId));
        txn.setReconciled(true);
        return toTransactionDto(bankTransactionRepository.save(txn));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private BankAccount findOwned(UUID id, UUID companyId) {
        return bankAccountRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Bank account not found: " + id));
    }

    private BankAccountDto toAccountDto(BankAccount a) {
        long unreconciled = bankTransactionRepository
                .countByCompanyIdAndBankAccountIdAndReconciledFalse(a.getCompanyId(), a.getId());
        return new BankAccountDto(a.getId(), a.getCompanyId(), a.getAccountName(),
                a.getAccountNumber(), a.getBankName(), a.getCurrentBalance(), a.isActive(), unreconciled);
    }

    private BankTransactionDto toTransactionDto(BankTransaction t) {
        return new BankTransactionDto(t.getId(), t.getBankAccountId(), t.getTransactionDate(),
                t.getType(), t.getAmount(), t.getDescription(), t.getSourceType(), t.getSourceId(),
                t.isReconciled(), t.getStatementReference(), t.getCreatedAt());
    }
}
