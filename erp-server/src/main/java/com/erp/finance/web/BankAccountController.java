package com.erp.finance.web;

import com.erp.finance.application.BankAccountService;
import com.erp.finance.web.dto.BankAccountDto;
import com.erp.finance.web.dto.BankTransactionDto;
import com.erp.finance.web.dto.CreateBankAccountRequest;
import com.erp.finance.web.dto.RecordBankTransactionRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class BankAccountController {

    private final BankAccountService service;

    @GetMapping("/finance/bank-accounts")
    public List<BankAccountDto> listAccounts() {
        return service.listAccounts();
    }

    @PostMapping("/finance/bank-accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public BankAccountDto createAccount(@Valid @RequestBody CreateBankAccountRequest request) {
        return service.createAccount(request);
    }

    @GetMapping("/finance/bank-accounts/{id}")
    public BankAccountDto getAccount(@PathVariable UUID id) {
        return service.getAccount(id);
    }

    @DeleteMapping("/finance/bank-accounts/{id}")
    public BankAccountDto deactivateAccount(@PathVariable UUID id) {
        return service.deactivateAccount(id);
    }

    @PostMapping("/finance/bank-accounts/{id}/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public BankTransactionDto recordTransaction(@PathVariable UUID id,
                                                @Valid @RequestBody RecordBankTransactionRequest request) {
        return service.recordTransaction(id, request);
    }

    @GetMapping("/finance/bank-accounts/{id}/transactions")
    public Page<BankTransactionDto> listTransactions(
            @PathVariable UUID id,
            @PageableDefault(size = 30, sort = "transactionDate") Pageable pageable) {
        return service.listTransactions(id, pageable);
    }

    @PostMapping("/finance/bank-accounts/{accountId}/transactions/{transactionId}/reconcile")
    public BankTransactionDto markReconciled(@PathVariable UUID accountId,
                                             @PathVariable UUID transactionId) {
        return service.markReconciled(accountId, transactionId);
    }
}
