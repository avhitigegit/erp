package com.erp.inventory.application;

import com.erp.inventory.domain.ItemCategory;
import com.erp.inventory.infrastructure.ItemCategoryRepository;
import com.erp.inventory.web.dto.CreateItemCategoryRequest;
import com.erp.inventory.web.dto.ItemCategoryDto;
import com.erp.platform.api.HasPermission;
import com.erp.platform.api.PlatformApi;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ItemCategoryService {

    private final ItemCategoryRepository categoryRepository;
    private final PlatformApi platformApi;

    @Transactional(readOnly = true)
    public List<ItemCategoryDto> listAsTree() {
        UUID companyId = platformApi.getCurrentCompanyId();
        List<ItemCategory> all = categoryRepository.findByCompanyId(companyId);

        Map<UUID, ItemCategoryDto> dtoMap = all.stream()
                .collect(Collectors.toMap(ItemCategory::getId, c -> toDto(c, List.of())));

        // attach children
        for (ItemCategory cat : all) {
            if (cat.getParentId() != null) {
                ItemCategoryDto parent = dtoMap.get(cat.getParentId());
                if (parent != null) {
                    ItemCategoryDto child = dtoMap.get(cat.getId());
                    dtoMap.put(cat.getParentId(), new ItemCategoryDto(
                            parent.id(), parent.companyId(), parent.parentId(),
                            parent.code(), parent.name(), parent.description(), parent.status(),
                            append(parent.children(), child)));
                }
            }
        }

        return dtoMap.values().stream()
                .filter(d -> d.parentId() == null)
                .sorted((a, b) -> a.code().compareToIgnoreCase(b.code()))
                .toList();
    }

    @HasPermission("inventory:manage_items")
    @Transactional
    public ItemCategoryDto createCategory(CreateItemCategoryRequest request) {
        UUID companyId = platformApi.getCurrentCompanyId();

        if (categoryRepository.findByCompanyIdAndCode(companyId, request.code()).isPresent()) {
            throw new IllegalArgumentException("Category code '" + request.code() + "' already exists");
        }
        if (request.parentId() != null) {
            categoryRepository.findById(request.parentId())
                    .orElseThrow(() -> new EntityNotFoundException("Parent category not found: " + request.parentId()));
        }

        ItemCategory cat = new ItemCategory();
        cat.setCompanyId(companyId);
        cat.setCode(request.code());
        cat.setName(request.name());
        cat.setDescription(request.description());
        cat.setParentId(request.parentId());

        return toDto(categoryRepository.save(cat), List.of());
    }

    @HasPermission("inventory:manage_items")
    @Transactional
    public ItemCategoryDto updateCategory(UUID id, CreateItemCategoryRequest request) {
        ItemCategory cat = findOwned(id);
        if (request.name() != null)        cat.setName(request.name());
        if (request.description() != null) cat.setDescription(request.description());
        return toDto(categoryRepository.save(cat), List.of());
    }

    @HasPermission("inventory:manage_items")
    @Transactional
    public void deleteCategory(UUID id) {
        ItemCategory cat = findOwned(id);
        categoryRepository.delete(cat);
    }

    // ── helpers ──────────────────────────────────────────────────────────────────

    public ItemCategory findOwned(UUID id) {
        ItemCategory cat = categoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Item category not found: " + id));
        if (!cat.getCompanyId().equals(platformApi.getCurrentCompanyId())) {
            throw new EntityNotFoundException("Item category not found: " + id);
        }
        return cat;
    }

    private ItemCategoryDto toDto(ItemCategory c, List<ItemCategoryDto> children) {
        return new ItemCategoryDto(c.getId(), c.getCompanyId(), c.getParentId(),
                c.getCode(), c.getName(), c.getDescription(), c.getStatus(), children);
    }

    private List<ItemCategoryDto> append(List<ItemCategoryDto> existing, ItemCategoryDto child) {
        var list = new java.util.ArrayList<>(existing);
        list.add(child);
        return List.copyOf(list);
    }
}
