package com.erp.inventory.api;

import java.util.List;
import java.util.UUID;

/**
 * Public API for the inventory module.
 * This is the ONLY way other modules may interact with inventory.
 */
public interface InventoryApi {

    ItemDto getItem(UUID id);

    List<ItemDto> searchItems(String query, UUID companyId);
}
