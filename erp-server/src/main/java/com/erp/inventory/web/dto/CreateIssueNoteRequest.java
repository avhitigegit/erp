package com.erp.inventory.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateIssueNoteRequest(
        @NotNull UUID storeId,
        @NotBlank String issuedToType,
        UUID issuedToId,
        @NotBlank String issuedToLabel,
        @NotBlank String purpose,
        @NotNull LocalDate issuedDate,
        @NotEmpty @Valid List<IssueNoteLineRequest> lines
) {}
