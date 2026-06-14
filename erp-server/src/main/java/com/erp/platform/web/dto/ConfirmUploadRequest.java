package com.erp.platform.web.dto;

import jakarta.validation.constraints.NotNull;

public record ConfirmUploadRequest(@NotNull Long sizeBytes) {}
