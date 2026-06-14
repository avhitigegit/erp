package com.erp.procurement.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CancelPORequest(@NotBlank String reason) {}
