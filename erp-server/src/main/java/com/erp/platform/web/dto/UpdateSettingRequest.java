package com.erp.platform.web.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateSettingRequest(@NotNull String value) {}
