package com.erp.platform.api;

import com.erp.platform.application.AuditEntry;
import com.erp.platform.application.AuditService;
import com.erp.platform.application.CurrentUser;
import com.erp.platform.infrastructure.audit.ApplicationContextHolder;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Id;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostUpdate;
import jakarta.persistence.PreRemove;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Field;
import java.util.UUID;

/**
 * JPA entity listener that writes an audit log entry on CREATE, UPDATE, and DELETE.
 * Apply via @EntityListeners(AuditEntityListener.class) on each @Audited entity.
 *
 * Before-state is captured for DELETE only; after-state for CREATE and UPDATE.
 * The listener is not a Spring bean — it retrieves Spring services via ApplicationContextHolder.
 */
@Slf4j
public class AuditEntityListener {

    @PostPersist
    public void onPostPersist(Object entity) {
        publish(entity, "CREATE", null, entity);
    }

    @PostUpdate
    public void onPostUpdate(Object entity) {
        publish(entity, "UPDATE", null, entity);
    }

    @PreRemove
    public void onPreRemove(Object entity) {
        publish(entity, "DELETE", entity, null);
    }

    // ── internals ────────────────────────────────────────────────────────────────

    private void publish(Object entity, String action, Object beforeEntity, Object afterEntity) {
        AuditService auditService = ApplicationContextHolder.getBean(AuditService.class);
        ObjectMapper objectMapper = ApplicationContextHolder.getBean(ObjectMapper.class);
        if (auditService == null || objectMapper == null) return;

        UUID entityId = extractId(entity);
        if (entityId == null) return;

        String beforeJson = toJson(objectMapper, beforeEntity);
        String afterJson  = toJson(objectMapper, afterEntity);

        UUID   actorId       = null;
        String actorUsername = null;
        UUID   companyId     = null;
        String ipAddress     = null;

        try {
            CurrentUser currentUser = ApplicationContextHolder.getBean(CurrentUser.class);
            if (currentUser != null && currentUser.isAuthenticated()) {
                actorId       = currentUser.getUserId();
                actorUsername = currentUser.getUsername();
                companyId     = currentUser.getCompanyId();
            }
        } catch (Exception ignored) {
            // Not in web request context (e.g., Flyway seed, background job)
        }

        try {
            var attrs = RequestContextHolder.getRequestAttributes();
            if (attrs instanceof ServletRequestAttributes sra) {
                var req = sra.getRequest();
                ipAddress = req.getHeader("X-Forwarded-For");
                if (ipAddress == null) ipAddress = req.getRemoteAddr();
            }
        } catch (Exception ignored) {}

        auditService.log(new AuditEntry(
                companyId,
                entity.getClass().getSimpleName(),
                entityId,
                action,
                beforeJson,
                afterJson,
                actorId,
                actorUsername,
                ipAddress
        ));
    }

    private UUID extractId(Object entity) {
        Class<?> cls = entity.getClass();
        while (cls != null && cls != Object.class) {
            for (Field field : cls.getDeclaredFields()) {
                if (field.isAnnotationPresent(Id.class)) {
                    field.setAccessible(true);
                    try {
                        Object val = field.get(entity);
                        return val instanceof UUID u ? u : null;
                    } catch (IllegalAccessException e) {
                        return null;
                    }
                }
            }
            cls = cls.getSuperclass();
        }
        return null;
    }

    private String toJson(ObjectMapper mapper, Object entity) {
        if (entity == null) return null;
        try {
            return mapper.writeValueAsString(entity);
        } catch (Exception e) {
            log.warn("Could not serialize entity for audit: {}", e.getMessage());
            return null;
        }
    }
}
