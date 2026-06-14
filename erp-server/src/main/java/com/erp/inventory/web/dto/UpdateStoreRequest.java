package com.erp.inventory.web.dto;

import java.util.UUID;

public record UpdateStoreRequest(
        String name,
        UUID projectSiteId,
        String address,
        String status
) {}
