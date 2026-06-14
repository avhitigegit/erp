package com.erp.platform.web.dto;

import java.time.Instant;
import java.util.UUID;

public record AttachmentDto(
        UUID id,
        UUID companyId,
        String ownerType,
        UUID ownerId,
        String s3Key,
        String originalFilename,
        String contentType,
        Long sizeBytes,
        UUID uploadedBy,
        Instant uploadedAt
) {}
