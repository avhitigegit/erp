package com.erp.platform.web.dto;

import java.util.UUID;

public record UploadUrlResponse(
        String presignedPutUrl,
        UUID attachmentId,
        String s3Key
) {}
