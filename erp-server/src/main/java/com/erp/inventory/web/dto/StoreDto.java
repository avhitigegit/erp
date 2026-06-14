package com.erp.inventory.web.dto;

import java.util.UUID;

public record StoreDto(
        UUID id,
        UUID companyId,
        String code,
        String name,
        String type,
        UUID projectSiteId,
        String address,
        String status
) {}
