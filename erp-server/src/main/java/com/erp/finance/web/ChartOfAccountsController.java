package com.erp.finance.web;

import com.erp.finance.application.ChartOfAccountsService;
import com.erp.finance.web.dto.ChartOfAccountDto;
import com.erp.finance.web.dto.CreateAccountRequest;
import com.erp.finance.web.dto.UpdateAccountRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/finance/accounts")
@RequiredArgsConstructor
public class ChartOfAccountsController {

    private final ChartOfAccountsService service;

    @GetMapping
    public List<ChartOfAccountDto> list() {
        return service.listAccounts();
    }

    @GetMapping("/{id}")
    public ChartOfAccountDto get(@PathVariable UUID id) {
        return service.getAccount(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChartOfAccountDto create(@Valid @RequestBody CreateAccountRequest request) {
        return service.createAccount(request);
    }

    @PutMapping("/{id}")
    public ChartOfAccountDto update(@PathVariable UUID id,
                                    @RequestBody UpdateAccountRequest request) {
        return service.updateAccount(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.deleteAccount(id);
    }
}
