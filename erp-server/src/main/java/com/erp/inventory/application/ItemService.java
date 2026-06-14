package com.erp.inventory.application;

import com.erp.inventory.api.ItemDto;
import com.erp.inventory.domain.Item;
import com.erp.inventory.domain.ItemCategory;
import com.erp.inventory.infrastructure.ItemCategoryRepository;
import com.erp.inventory.infrastructure.ItemRepository;
import com.erp.inventory.web.dto.CreateItemRequest;
import com.erp.inventory.web.dto.UpdateItemRequest;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ItemService {

    private final ItemRepository itemRepository;
    private final ItemCategoryRepository categoryRepository;
    private final PlatformApi platformApi;

    @HasPermission("inventory:manage_items")
    @Transactional
    public ItemDto createItem(CreateItemRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();

        if (itemRepository.findByCompanyIdAndCode(companyId, request.code()).isPresent()) {
            throw new IllegalArgumentException("Item code '" + request.code() + "' already exists");
        }

        Item item = new Item();
        item.setCompanyId(companyId);
        item.setCode(request.code());
        item.setName(request.name());
        item.setCategoryId(request.categoryId());
        item.setUnitOfMeasure(request.unitOfMeasure());
        item.setReorderLevel(request.reorderLevel());
        item.setCreatedBy(platformApi.getCurrentUserId());
        item.setUpdatedBy(platformApi.getCurrentUserId());

        return toDto(itemRepository.save(item));
    }

    @HasPermission("inventory:manage_items")
    @Transactional
    public ItemDto updateItem(UUID id, UpdateItemRequest request) {
        Item item = findOwned(id);

        if (request.name() != null)          item.setName(request.name());
        if (request.categoryId() != null)    item.setCategoryId(request.categoryId());
        if (request.unitOfMeasure() != null) item.setUnitOfMeasure(request.unitOfMeasure());
        if (request.reorderLevel() != null)  item.setReorderLevel(request.reorderLevel());
        if (request.status() != null)        item.setStatus(request.status());
        item.setUpdatedBy(platformApi.getCurrentUserId());

        return toDto(itemRepository.save(item));
    }

    @HasPermission("inventory:manage_items")
    @Transactional
    public void deleteItem(UUID id) {
        Item item = findOwned(id);
        item.setDeleted(true);
        itemRepository.save(item);
    }

    @Transactional(readOnly = true)
    public ItemDto getItem(UUID id) {
        return toDto(findOwned(id));
    }

    @Transactional(readOnly = true)
    public Page<ItemDto> searchItems(String search, UUID categoryId, String status, Pageable pageable) {
        UUID companyId = platformApi.getCurrentCompanyId();

        Specification<Item> spec = (root, query, cb) -> cb.equal(root.get("companyId"), companyId);

        if (categoryId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("categoryId"), categoryId));
        }
        if (status != null && !status.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("code")), pattern)
            ));
        }

        return itemRepository.findAll(spec, pageable).map(this::toDto);
    }

    @Transactional(readOnly = true)
    public List<ItemDto> searchByQuery(String query, UUID companyId) {
        Specification<Item> spec = (root, q, cb) -> cb.equal(root.get("companyId"), companyId);
        if (query != null && !query.isBlank()) {
            String pattern = "%" + query.toLowerCase() + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("code")), pattern)
            ));
        }
        return itemRepository.findAll(spec).stream().map(this::toDto).toList();
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    public Item findOwned(UUID id) {
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Item not found: " + id));
        if (!item.getCompanyId().equals(platformApi.getCurrentCompanyId())) {
            throw new EntityNotFoundException("Item not found: " + id);
        }
        return item;
    }

    ItemDto toDto(Item item) {
        String categoryName = null;
        if (item.getCategoryId() != null) {
            categoryName = categoryRepository.findById(item.getCategoryId())
                    .map(ItemCategory::getName)
                    .orElse(null);
        }
        return new ItemDto(
                item.getId(), item.getCompanyId(), item.getCode(), item.getName(),
                item.getCategoryId(), categoryName,
                item.getUnitOfMeasure(), item.getReorderLevel(),
                item.getAverageCost(), item.getStatus());
    }
}
