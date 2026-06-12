package com.erp.platform.application;

import com.erp.platform.infrastructure.security.AuthDetails;
import lombok.Getter;
import org.springframework.aop.framework.AopContext;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.WebApplicationContext;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@Scope(value = WebApplicationContext.SCOPE_REQUEST, proxyMode = ScopedProxyMode.TARGET_CLASS)
@Getter
public class CurrentUser {

    private final UUID userId;
    private final UUID companyId;
    private final String username;
    private final Set<String> permissions;

    public CurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof UsernamePasswordAuthenticationToken token
                && auth.isAuthenticated()
                && token.getPrincipal() instanceof UUID) {
            this.userId = (UUID) token.getPrincipal();
            if (token.getDetails() instanceof AuthDetails details) {
                this.companyId = details.companyId();
                this.username  = details.username();
            } else {
                this.companyId = null;
                this.username  = null;
            }
            this.permissions = token.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toUnmodifiableSet());
        } else {
            this.userId      = null;
            this.companyId   = null;
            this.username    = null;
            this.permissions = Set.of();
        }
    }

    public boolean hasPermission(String module, String action) {
        return permissions.contains(module + ":" + action);
    }

    public boolean isAuthenticated() {
        return userId != null;
    }
}
