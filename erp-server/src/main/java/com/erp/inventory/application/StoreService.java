package com.erp.inventory.application;

import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import com.erp.inventory.domain.Store;
import com.erp.inventory.infrastructure.StoreRepository;
import com.erp.inventory.web.dto.CreateStoreRequest;
import com.erp.inventory.web.dto.StoreDto;
import com.erp.inventory.web.dto.UpdateStoreRequest;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreRepository storeRepository;
    private final PlatformApi platformApi;

    @HasPermission("inventory:manage_items")
    @Transactional
    public StoreDto createStore(CreateStoreRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();
        if (storeRepository.findByCompanyIdAndCode(companyId, request.code()).isPresent()) {
            throw new IllegalArgumentException("Store code '" + request.code() + "' already exists");
        }

        Store store = new Store();
        store.setCompanyId(companyId);
        store.setCode(request.code());
        store.setName(request.name());
        store.setType(request.type());
        store.setProjectSiteId(request.projectSiteId());
        store.setAddress(request.address());

        return toDto(storeRepository.save(store));
    }

    @HasPermission("inventory:manage_items")
    @Transactional
    public StoreDto updateStore(UUID id, UpdateStoreRequest request) {
        Store store = findOwned(id);
        if (request.name() != null)          store.setName(request.name());
        if (request.projectSiteId() != null) store.setProjectSiteId(request.projectSiteId());
        if (request.address() != null)       store.setAddress(request.address());
        if (request.status() != null)        store.setStatus(request.status());
        return toDto(storeRepository.save(store));
    }

    @Transactional(readOnly = true)
    public StoreDto getStore(UUID id) {
        return toDto(findOwned(id));
    }

    @Transactional(readOnly = true)
    public List<StoreDto> listStores() {
        return storeRepository.findByCompanyId(platformApi.getCurrentCompanyId())
                .stream().map(this::toDto).toList();
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    Store findOwned(UUID id) {
        UUID companyId = platformApi.getCurrentCompanyId();
        return storeRepository.findByCompanyIdAndId(companyId, id)
                .orElseThrow(() -> new EntityNotFoundException("Store not found: " + id));
    }

    private StoreDto toDto(Store s) {
        return new StoreDto(s.getId(), s.getCompanyId(), s.getCode(), s.getName(),
                s.getType(), s.getProjectSiteId(), s.getAddress(), s.getStatus());
    }
}
