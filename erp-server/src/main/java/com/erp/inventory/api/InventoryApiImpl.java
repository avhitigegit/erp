package com.erp.inventory.api;

import com.erp.inventory.application.ItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class InventoryApiImpl implements InventoryApi {

    private final ItemService itemService;

    @Override
    public ItemDto getItem(UUID id) {
        return itemService.getItem(id);
    }

    @Override
    public List<ItemDto> searchItems(String query, UUID companyId) {
        return itemService.searchByQuery(query, companyId);
    }
}
