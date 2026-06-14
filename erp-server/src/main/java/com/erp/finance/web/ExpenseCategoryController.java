package com.erp.finance.web;

import com.erp.finance.application.ExpenseCategoryService;
import com.erp.finance.web.dto.CreateExpenseCategoryRequest;
import com.erp.finance.web.dto.ExpenseCategoryDto;
import com.erp.finance.web.dto.UpdateExpenseCategoryRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/finance/expense-categories")
@RequiredArgsConstructor
public class ExpenseCategoryController {

    private final ExpenseCategoryService service;

    @GetMapping
    public List<ExpenseCategoryDto> list() {
        return service.listActive();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseCategoryDto create(@Valid @RequestBody CreateExpenseCategoryRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public ExpenseCategoryDto update(@PathVariable UUID id,
                                     @RequestBody UpdateExpenseCategoryRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
