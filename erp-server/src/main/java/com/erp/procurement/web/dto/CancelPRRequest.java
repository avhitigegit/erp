package com.erp.procurement.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelPRRequest(@NotBlank String reason) {}
