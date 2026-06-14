package com.erp.procurement.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record UpdatePRLinesRequest(@NotEmpty @Valid List<PRLineRequest> lines) {}
