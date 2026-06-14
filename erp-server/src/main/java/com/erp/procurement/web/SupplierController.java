package com.erp.procurement.web;

import com.erp.procurement.application.SupplierService;
import com.erp.procurement.web.dto.CreateSupplierRequest;
import com.erp.procurement.web.dto.SupplierDto;
import com.erp.procurement.web.dto.SupplierListItemDto;
import com.erp.procurement.web.dto.UpdateSupplierRequest;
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
@RequestMapping("/procurement/suppliers")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierService supplierService;

    @GetMapping
    public Page<SupplierListItemDto> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20) Pageable pageable) {
        return supplierService.listSuppliers(search, status, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SupplierDto create(@Valid @RequestBody CreateSupplierRequest request) {
        return supplierService.createSupplier(request);
    }

    @GetMapping("/{id}")
    public SupplierDto get(@PathVariable UUID id) {
        return supplierService.getSupplier(id);
    }

    @PutMapping("/{id}")
    public SupplierDto update(@PathVariable UUID id,
                              @Valid @RequestBody UpdateSupplierRequest request) {
        return supplierService.updateSupplier(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable UUID id) {
        supplierService.deactivateSupplier(id);
    }

    @GetMapping("/{id}/purchase-history")
    public List<Object> purchaseHistory(@PathVariable UUID id) {
        return List.of();
    }
}
