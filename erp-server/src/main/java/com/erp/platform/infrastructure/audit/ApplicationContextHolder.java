package com.erp.platform.infrastructure.audit;

import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

/**
 * Provides static access to the Spring ApplicationContext for use in
 * non-Spring-managed classes (e.g. JPA entity listeners).
 */
@Component
public class ApplicationContextHolder implements ApplicationContextAware {

    private static ApplicationContext context;

    @Override
    public void setApplicationContext(@NonNull ApplicationContext ctx) {
        context = ctx;
    }

    public static <T> T getBean(Class<T> cls) {
        if (context == null) return null;
        try {
            return context.getBean(cls);
        } catch (Exception e) {
            return null;
        }
    }
}
