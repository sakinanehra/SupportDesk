package com.supportdesk.security;

import com.supportdesk.common.exception.UnauthorizedException;
import com.supportdesk.user.entity.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * The ONE way services and controllers learn who is calling.
 * Tenant rule: companyId must always come from here, never from request bodies, params or headers.
 */
@Component
public class CurrentUser {

    public CustomUserDetails get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            throw new UnauthorizedException("Authentication required. Please sign in.");
        }
        return principal;
    }

    public Long id() {
        return get().getUserId();
    }

    public Long companyId() {
        return get().getCompanyId();
    }

    public Role role() {
        return get().getRole();
    }
}
