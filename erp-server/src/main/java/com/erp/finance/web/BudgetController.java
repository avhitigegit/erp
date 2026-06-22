package com.erp.finance.web;

import com.erp.finance.application.BudgetService;
import com.erp.finance.web.dto.BudgetDto;
import com.erp.finance.web.dto.CreateBudgetRequest;
import com.erp.finance.web.dto.OverspendResult;
import com.erp.finance.web.dto.UpdateBudgetRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService service;

    @GetMapping("/finance/budgets")
    public List<BudgetDto> listBudgets(@RequestParam(defaultValue = "0") int year) {
        int effectiveYear = year > 0 ? year : LocalDate.now().getYear();
        return service.listBudgets(effectiveYear);
    }

    @PostMapping("/finance/budgets")
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetDto createBudget(@Valid @RequestBody CreateBudgetRequest request) {
        return service.createBudget(request);
    }

    @PutMapping("/finance/budgets/{id}")
    public BudgetDto updateBudget(@PathVariable UUID id,
                                   @Valid @RequestBody UpdateBudgetRequest request) {
        return service.updateBudget(id, request);
    }

    @GetMapping("/finance/budgets/overspend-check")
    public OverspendResult checkOverspend(@RequestParam UUID categoryId,
                                          @RequestParam int year,
                                          @RequestParam int month,
                                          @RequestParam(required = false) BigDecimal additionalAmount) {
        return service.checkOverspend(categoryId, year, month, additionalAmount);
    }
}
