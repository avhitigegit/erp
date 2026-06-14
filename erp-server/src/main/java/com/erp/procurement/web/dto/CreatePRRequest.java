package com.erp.procurement.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreatePRRequest(
        UUID projectSiteId,
        @NotNull LocalDate neededBy,
        @NotBlank String purpose,
        String notes,
        @NotEmpty @Valid List<PRLineRequest> lines
) {}
