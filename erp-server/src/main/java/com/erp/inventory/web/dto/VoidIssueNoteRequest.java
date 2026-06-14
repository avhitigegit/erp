package com.erp.inventory.web.dto;

import jakarta.validation.constraints.NotBlank;

public record VoidIssueNoteRequest(@NotBlank String reason) {}
