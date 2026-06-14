package com.erp.platform.web.dto;

import java.util.Map;
import java.util.UUID;

public record NotificationRequest(
        UUID recipientUserId,
        String channel,
        String templateKey,
        Map<String, String> variables
) {}
