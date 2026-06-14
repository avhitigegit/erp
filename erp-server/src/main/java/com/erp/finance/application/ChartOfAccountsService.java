package com.erp.finance.application;

import com.erp.finance.domain.ChartOfAccount;
import com.erp.finance.infrastructure.ChartOfAccountRepository;
import com.erp.finance.web.dto.ChartOfAccountDto;
import com.erp.finance.web.dto.CreateAccountRequest;
import com.erp.finance.web.dto.UpdateAccountRequest;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChartOfAccountsService {

    private final ChartOfAccountRepository accountRepository;
    private final PlatformApi platformApi;

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public List<ChartOfAccountDto> listAccounts() {
        UUID companyId = platformApi.getCurrentCompanyId();
        return accountRepository.findByCompanyIdOrderByCodeAsc(companyId)
                .stream().map(this::toDto).toList();
    }

    @HasPermission("finance:view_ledger")
    @Transactional(readOnly = true)
    public ChartOfAccountDto getAccount(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return toDto(findOwned(id, companyId));
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public ChartOfAccountDto createAccount(CreateAccountRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        if (accountRepository.existsByCompanyIdAndCode(companyId, request.code())) {
            throw new IllegalArgumentException("Account code already exists: " + request.code());
        }

        ChartOfAccount account = new ChartOfAccount();
        account.setCompanyId(companyId);
        account.setCode(request.code());
        account.setName(request.name());
        account.setAccountType(request.accountType());
        account.setParentId(request.parentId());
        return toDto(accountRepository.save(account));
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public ChartOfAccountDto updateAccount(UUID id, UpdateAccountRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        ChartOfAccount account = findOwned(id, companyId);

        account.setName(request.name());
        account.setParentId(request.parentId());
        if (request.isActive() != null) account.setActive(request.isActive());
        return toDto(accountRepository.save(account));
    }

    @HasPermission("finance:view_ledger")
    @Transactional
    public void deleteAccount(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        ChartOfAccount account = findOwned(id, companyId);

        if (account.isSystem()) {
            throw new IllegalStateException("System accounts cannot be deleted");
        }
        accountRepository.delete(account);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    private ChartOfAccount findOwned(UUID id, UUID companyId) {
        return accountRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Account not found: " + id));
    }

    public ChartOfAccountDto toDto(ChartOfAccount a) {
        return new ChartOfAccountDto(a.getId(), a.getCompanyId(), a.getCode(), a.getName(),
                a.getAccountType(), a.getParentId(), a.isSystem(), a.isActive());
    }
}
