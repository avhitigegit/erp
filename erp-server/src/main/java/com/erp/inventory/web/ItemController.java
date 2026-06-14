package com.erp.inventory.web;

import com.erp.inventory.api.ItemDto;
import com.erp.inventory.application.ItemCategoryService;
import com.erp.inventory.application.ItemService;
import com.erp.inventory.web.dto.CreateItemCategoryRequest;
import com.erp.inventory.web.dto.CreateItemRequest;
import com.erp.inventory.web.dto.ItemCategoryDto;
import com.erp.inventory.web.dto.UpdateItemRequest;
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
public class ItemController {

    private final ItemCategoryService categoryService;
    private final ItemService itemService;

    // ── item categories ───────────────────────────────────────────────────────

    @GetMapping("/inventory/item-categories")
    public List<ItemCategoryDto> listCategories() {
        return categoryService.listAsTree();
    }

    @PostMapping("/inventory/item-categories")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemCategoryDto createCategory(@Valid @RequestBody CreateItemCategoryRequest request) {
        return categoryService.createCategory(request);
    }

    @PutMapping("/inventory/item-categories/{id}")
    public ItemCategoryDto updateCategory(@PathVariable UUID id,
                                          @Valid @RequestBody CreateItemCategoryRequest request) {
        return categoryService.updateCategory(id, request);
    }

    @DeleteMapping("/inventory/item-categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable UUID id) {
        categoryService.deleteCategory(id);
    }

    // ── items ─────────────────────────────────────────────────────────────────

    @GetMapping("/inventory/items")
    public Page<ItemDto> listItems(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String status,
            @PageableDefault(size = 20) Pageable pageable) {
        return itemService.searchItems(search, categoryId, status, pageable);
    }

    @PostMapping("/inventory/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemDto createItem(@Valid @RequestBody CreateItemRequest request) {
        return itemService.createItem(request);
    }

    @GetMapping("/inventory/items/{id}")
    public ItemDto getItem(@PathVariable UUID id) {
        return itemService.getItem(id);
    }

    @PutMapping("/inventory/items/{id}")
    public ItemDto updateItem(@PathVariable UUID id,
                              @RequestBody UpdateItemRequest request) {
        return itemService.updateItem(id, request);
    }

    @DeleteMapping("/inventory/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable UUID id) {
        itemService.deleteItem(id);
    }
}
