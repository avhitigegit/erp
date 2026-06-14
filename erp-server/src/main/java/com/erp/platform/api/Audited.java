package com.erp.platform.api;

import java.lang.annotation.*;

/**
 * Marks a JPA entity for automatic audit logging.
 * Pair with @EntityListeners(AuditEntityListener.class) on the entity class.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Audited {}
