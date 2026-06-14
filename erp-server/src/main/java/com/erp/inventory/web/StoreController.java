package com.erp.inventory.web;

import com.erp.inventory.application.StoreService;
import com.erp.inventory.web.dto.CreateStoreRequest;
import com.erp.inventory.web.dto.StoreDto;
import com.erp.inventory.web.dto.UpdateStoreRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/inventory/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    @GetMapping
    public List<StoreDto> list() {
        return storeService.listStores();
    }

    @PostMapping
    public ResponseEntity<StoreDto> create(@Valid @RequestBody CreateStoreRequest request) {
        StoreDto dto = storeService.createStore(request);
        return ResponseEntity.created(URI.create("/inventory/stores/" + dto.id())).body(dto);
    }

    @GetMapping("/{id}")
    public StoreDto get(@PathVariable UUID id) {
        return storeService.getStore(id);
    }

    @PutMapping("/{id}")
    public StoreDto update(@PathVariable UUID id, @Valid @RequestBody UpdateStoreRequest request) {
        return storeService.updateStore(id, request);
    }
}
