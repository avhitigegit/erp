package com.erp.platform.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateUserRequest(
        @NotBlank String username,
        @Email    String email,
        @NotBlank @Size(min = 8) String password,
        List<UUID> roleIds
) {}
