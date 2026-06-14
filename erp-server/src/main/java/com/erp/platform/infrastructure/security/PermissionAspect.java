package com.erp.platform.infrastructure.security;

import com.erp.platform.api.HasPermission;
import com.erp.platform.application.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class PermissionAspect {

    private final CurrentUser currentUser;

    @Around("@annotation(hasPermission)")
    public Object checkPermission(ProceedingJoinPoint pjp, HasPermission hasPermission) throws Throwable {
        String[] parts = hasPermission.value().split(":", 2);
        if (parts.length != 2 || !currentUser.hasPermission(parts[0], parts[1])) {
            throw new AccessDeniedException("Access denied: required permission '" + hasPermission.value() + "'");
        }
        return pjp.proceed();
    }
}
