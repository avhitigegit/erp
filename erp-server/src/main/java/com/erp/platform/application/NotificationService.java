package com.erp.platform.application;

import com.erp.platform.domain.AppSetting;
import com.erp.platform.domain.AppUser;
import com.erp.platform.domain.Notification;
import com.erp.platform.infrastructure.AppSettingRepository;
import com.erp.platform.infrastructure.AppUserRepository;
import com.erp.platform.infrastructure.EmailNotificationAdapter;
import com.erp.platform.infrastructure.NotificationRepository;
import com.erp.platform.infrastructure.SmsNotificationAdapter;
import com.erp.platform.web.dto.NotificationRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepo;
    private final AppUserRepository userRepo;
    private final AppSettingRepository settingRepo;
    private final EmailNotificationAdapter emailAdapter;
    private final SmsNotificationAdapter smsAdapter;
    private final CurrentUser currentUser;
    private final ObjectMapper objectMapper;

    @Transactional
    public void send(NotificationRequest request) {
        UUID companyId = currentUser.getCompanyId();

        // Resolve template synchronously (CurrentUser is request-scoped, not available in @Async threads)
        String body = resolveTemplate(request.templateKey(), request.variables(), companyId);
        String subject = formatSubject(request.templateKey());

        // Serialize variables as payload JSON
        String payload = serializePayload(request.variables());

        Notification notification = new Notification();
        notification.setCompanyId(companyId);
        notification.setRecipientUserId(request.recipientUserId());
        notification.setChannel(request.channel());
        notification.setTemplateKey(request.templateKey());
        notification.setPayload(payload);
        notification.setStatus("pending");
        notification = notificationRepo.save(notification);

        if ("email".equals(request.channel())) {
            String recipientEmail = userRepo.findById(request.recipientUserId())
                    .map(AppUser::getEmail)
                    .orElse(null);
            if (recipientEmail != null) {
                emailAdapter.send(notification.getId(), recipientEmail, subject, body);
            } else {
                log.warn("User {} has no email address; notification {} not dispatched",
                        request.recipientUserId(), notification.getId());
            }
        } else if ("sms".equals(request.channel())) {
            smsAdapter.send(notification.getId(), body);
        }
    }

    private String resolveTemplate(String templateKey, Map<String, String> variables, UUID companyId) {
        String template = settingRepo.findByCompanyIdAndKey(companyId, "template." + templateKey)
                .map(AppSetting::getValue)
                .orElseGet(() -> buildFallbackTemplate(templateKey, variables));

        if (variables != null) {
            for (var entry : variables.entrySet()) {
                template = template.replace("{" + entry.getKey() + "}", entry.getValue());
            }
        }
        return template;
    }

    private String buildFallbackTemplate(String templateKey, Map<String, String> variables) {
        StringBuilder sb = new StringBuilder("Notification: ").append(templateKey).append("\n\n");
        if (variables != null) {
            variables.forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n"));
        }
        return sb.toString();
    }

    private String formatSubject(String templateKey) {
        return templateKey.replace(".", " ").replace("_", " ");
    }

    private String serializePayload(Map<String, String> variables) {
        if (variables == null || variables.isEmpty()) return "{}";
        try {
            return objectMapper.writeValueAsString(variables);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
