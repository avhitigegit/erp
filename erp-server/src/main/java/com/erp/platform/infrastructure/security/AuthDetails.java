package com.erp.platform.infrastructure.security;

import java.util.UUID;

public record AuthDetails(UUID companyId, String username) {}
