package com.erp.platform.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UploadUrlRequest(
        @NotBlank String ownerType,
        @NotNull UUID ownerId,
        @NotBlank String filename,
        @NotBlank String contentType
) {}
